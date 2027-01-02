// Roughly when the user runs out of beans, by the app's own rules (app/src/main/java/com/brewprint/data/RunOut.kt).
// fixtures/run-out.json holds the two together: both test suites work through it.
import { type BeanBatch, type Beans, type BrewRecord } from "./brews.ts";

/** Whole days with no brew logged that make a break. */
const BREAK_DAYS = 3;
/** The days a pace is taken over. */
const PACE_DAYS = 14;
/** A weight typed with too many digits still gives a date the calendar holds. */
const MAX_DAYS_LEFT = 36_500;
const DAY = 86_400_000;

export interface RunOut {
  /** "no_weight": no bag in the library has a weight. "no_brews": nothing has been brewed yet. */
  status: "estimate" | "on_break" | "out" | "no_weight" | "no_brews";
  /** Null on a break, which puts it on hold, and with nothing left. */
  runOutDate: string | null;
  gramsLeft: number | null;
  gramsPerDay: number | null;
  lastBrewDate: string | null;
}

/** A brew with its day on the user's calendar, as days since 1970. */
interface Logged {
  brew: BrewRecord;
  day: number;
}

/** A bag that counts: it has a weight, and hasn't been finished by buying its archived beans again. */
const counted = (bag?: BeanBatch) => bag?.weight != null && !bag.finished;

/** The bag a brew came from. A brew from before batches came from the oldest. Undefined once the bag is deleted. */
function bagOf(beans: Beans, brew: BrewRecord): BeanBatch | undefined {
  const bags = beans.batches ?? [];
  // Of bags added at the same moment, the earlier in the list is the older.
  return brew.batchId == null
    ? bags.toSorted((a, b) => a.addedAt - b.addedAt)[0]
    : bags.find((bag) => bag.id === brew.batchId);
}

/** [now] and the brews are placed on the calendar of [timeZone], an IANA name; an unknown one throws a RangeError. */
export function runOut(beans: Beans[], brews: BrewRecord[], now: number, timeZone: string): RunOut {
  const calendar = new Intl.DateTimeFormat("en-CA", { timeZone, year: "numeric", month: "2-digit", day: "2-digit" });
  const dayOf = (time: number) => Date.parse(calendar.format(time)) / DAY;
  const date = (day: number) => new Date(day * DAY).toISOString().slice(0, 10);

  const nothing = { runOutDate: null, gramsLeft: null, gramsPerDay: null, lastBrewDate: null };
  const active = beans.filter((item) => !item.archived);
  if (!active.some((item) => item.batches?.some(counted))) return { status: "no_weight", ...nothing };
  const logged: Logged[] = brews.toSorted((a, b) => a.startedAt - b.startedAt)
    .map((brew) => ({ brew, day: dayOf(brew.startedAt) }));
  const last = logged.at(-1);
  if (!last) return { status: "no_brews", ...nothing };
  const today = dayOf(now);

  // What each brew took from its bag: its dose, and after "Not a break" the usual pace for each day without one.
  const taken = logged.map(({ brew, day }, index) => {
    const gap = (logged[index + 1]?.day ?? today) - day - 1;
    const unlogged = brew.unloggedAfter && gap >= BREAK_DAYS ? gap * pace(logged.slice(0, index + 1)) : 0;
    return { brew, grams: brew.recipe.dose + unlogged };
  });
  // Bags of the same beans are one amount, so it doesn't matter which of them a brew was logged to.
  const left = sum(active.map((item) => {
    const weights = (item.batches ?? []).filter(counted).map((bag) => bag.weight ?? 0);
    const brewed = taken.filter(({ brew }) => brew.beans.id === item.id && counted(bagOf(item, brew)));
    return Math.max(0, sum(weights) - sum(brewed.map(({ grams }) => grams)));
  }));
  const perDay = pace(logged);
  const daysLeft = Math.min(Math.round(left / perDay), MAX_DAYS_LEFT);
  const onBreak = today - last.day - 1 >= BREAK_DAYS && !last.brew.unloggedAfter;
  const status = daysLeft <= 0 ? "out" : onBreak ? "on_break" : "estimate";
  return {
    status,
    runOutDate: status === "estimate" ? date(today + daysLeft) : null,
    gramsLeft: Math.round(left * 10) / 10,
    gramsPerDay: Math.round(perDay * 10) / 10,
    lastBrewDate: date(last.day),
  };
}

/**
 * Grams a day over the PACE_DAYS days up to the last of [logged], which is in date order, or since the first brew when
 * that is more recent. A break's days are left out and earlier ones taken instead; shorter gaps count as days without
 * coffee.
 */
function pace(logged: Logged[]): number {
  let days = 0;
  let grams = 0;
  let later: number | undefined;
  for (const { brew, day } of logged.toReversed()) {
    if (day !== later) {
      const gap = later === undefined ? 0 : later - day - 1;
      days += 1 + (gap < BREAK_DAYS ? gap : 0);
      if (days > PACE_DAYS) return grams / PACE_DAYS;
      later = day;
    }
    grams += brew.recipe.dose;
  }
  return grams / days;
}

const sum = (values: number[]) => values.reduce((total, value) => total + value, 0);
