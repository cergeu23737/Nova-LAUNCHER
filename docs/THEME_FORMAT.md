# Nova Octavia Power theme format

A `.theme-nova` file is a UTF-8 JSON document. It is data-only: scripts, executable code, dynamic imports, and remote code are not supported.

## Version 1 example

```json
{
  "format": "nova-theme",
  "version": 1,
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
  }
}
```

## Supported tokens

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

Color values must use six-digit hex notation such as `#AABBCC`. The current importer accepts files up to 512 KB. Missing or malformed optional colors fall back to engine defaults.

## Planned extensions

Future compatible versions may add icon treatments, wallpaper references, typography, spacing, widget presets, and packaged image assets. The current v1 engine applies the color palette and shared component corner radius only.