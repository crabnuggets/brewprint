import { assertEquals, assertThrows } from "@std/assert";
import { type Beans, type BrewRecord } from "./brews.ts";
import { runOut } from "./run_out.ts";

interface Fixture {
  zone: string;
  /** The time of day, with the zone's offset, of every brew and of "now". */
  time: string;
  cases: {
    name: string;
    today: string;
    beans: Beans[];
    brews: { beans: string; batch: string | null; dose: number; on: string[]; unloggedAfter?: boolean }[];
    runOut: unknown;
  }[];
}
const fixture: Fixture = JSON.parse(await Deno.readTextFile(new URL("fixtures/run-out.json", import.meta.url)));
const at = (date: string) => Date.parse(date + fixture.time);

for (const { name, today, beans, brews, runOut: expected } of fixture.cases) {
  Deno.test(`run-out: ${name}`, () => {
    const records = brews.flatMap(({ beans, batch, dose, on, unloggedAfter }) =>
      on.map((date) => ({ startedAt: at(date), beans: { id: beans }, batchId: batch, recipe: { dose }, unloggedAfter }))
    ) as BrewRecord[];
    assertEquals<unknown>(runOut(beans, records, at(today), fixture.zone), expected);
  });
}

Deno.test("run-out refuses a time zone it doesn't know", () => {
  assertThrows(() => runOut([], [], 0, "Mars/Olympus"), RangeError);
});
