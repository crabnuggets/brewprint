# Grinder dial wheel

`render_wheel.py` models the grinder dial wheel in Blender and renders the image layers the app draws. Change the wheel's look here and render again; don't edit the images by hand.

## Render

Use Blender 4.5 LTS. The portable zip from [blender.org](https://download.blender.org/release/Blender4.5/) works without installing.

```sh
blender -b --factory-startup -P tools/grinder-wheel/render_wheel.py -- --out <folder>
```

The app's layers are the WebP files in `app/src/main/res/drawable-nodpi/`. To replace them, render with `--ext webp` and copy the five `wheel_*.webp` files there.

| Option | Default | Meaning |
| --- | --- | --- |
| `--out` | required | Folder for the layers. Intermediate renders go in `work/` inside it. |
| `--only` | `metal,matte,glass,ring` | Which layers to render. |
| `--radius-px` | `400` | The wheel's radius in pixels. The wheel is 112 dp in the dialog, so 400 px is about 3.6 px a dp. |
| `--samples` | `256` | Cycles samples. 64 at `--radius-px 240` is enough to check a change. |
| `--ext` | `png` | `png` or `webp`. |

All layers take about 20 minutes on a 14-thread CPU at the defaults.

## Layers

| File | What it is |
| --- | --- |
| `wheel_<finish>_body` | The disc, knurled bezel, hub, lighting and shadow for `metal`, `matte` or `glass`. It never turns. |
| `wheel_ring_dark`, `wheel_ring_light` | The 120 tick marks alone, in dark or light ink. The app turns this layer 3° a tick. |

The body covers the wheel from 1.2 radii left of its centre to 0.05 radii right of it, and 1.2 radii above and below. The ring is a square 0.93 radii each way from the centre.

## Why the body never turns

Everything on the body repeats every 3°, one tick: the face is brushed in circles and the bezel has 240 knurls. The wheel only rests on whole ticks, so the body looks the same at every setting, and its highlights stay where the light is, as they would on a real wheel. Keep it that way: `KNURLS` must be a multiple of `TICKS`, and nothing on the body may mark one direction.

The tick marks repeat every 15°, so they turn. They are rendered under even light from all round, so they look right at any angle.

The glass body is rendered over a black and a white sheet. The difference between the two is what the glass lets through, and becomes the layer's transparency, so the dialog shows through the glass in any theme.
