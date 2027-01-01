# Nova Octavia Power theme format

A `.theme-nova` file is a UTF-8 JSON document. It is data-only: scripts, executable code, dynamic imports, and remote code are not supported.

## Version 2 example

```json
{
  "format": "nova-theme",
  "version": 2,
  "name": "My Nova Theme",
  "category": "Custom",
  "style": "My Nova Theme",
  "author": "Your name",
  "description": "A theme made with Nova Creator",
  "cornerRadiusDp": 18,
  "colors": {
    "background": "#101116",
    "surface": "#1A1C23",
    "card": "#1A1C23",
    "primary": "#B8C7FF",
    "secondary": "#8296BE",
    "muted": "#BEC2CD",
    "onBackground": "#FFFFFF"
  },
  "visuals": {
    "layout": "grid",
    "backgroundStyle": "solid",
    "tileStyle": "glass",
    "columns": 3,
    "showClock": true
  }
}
```

## Palette tokens

| Token | Meaning |
|---|---|
| `background` | Main launcher background |
| `surface` | Secondary surface color |
| `card` | Card and component surface color |
| `primary` | Accent color |
| `secondary` | Secondary accent |
| `muted` | Muted text and supporting content |
| `onBackground` | Main text color |
| `cornerRadiusDp` | Component corner radius, clamped to 4–32 dp |

## Visual tokens

| Token | Allowed values | Meaning |
|---|---|---|
| `layout` | `grid`, `dashboard`, `list` | Application arrangement |
| `backgroundStyle` | `solid`, `gradient` | Background treatment reserved for renderer support |
| `tileStyle` | `flat`, `glass`, `outlined` | Application tile treatment |
| `columns` | 2–5 | Preferred tile columns; list layout uses one |
| `showClock` | boolean | Show the clock/greeting heading |

Version 1 themes remain importable. Missing or invalid optional fields use safe defaults. The importer accepts files up to 512 KB. Themes are data-only and cannot execute code or load remote resources.
