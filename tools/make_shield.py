"""Writes the shield vector drawables (brand mark + launcher layers) from the traced outlines in shield.json."""
import json, sys
d = json.load(open(sys.argv[1])); res = sys.argv[2]
x0, y0, x1, y1 = d['b']
TEAL, DARK = '#FF3BA2C2', '#FF37383B'

def path(poly, sx, sy, ox, oy):
    pts = [(ox + (x - x0) * sx, oy + (y - y0) * sy) for y, x in poly]
    s = 'M%.2f,%.2f' % pts[0] + ''.join('L%.2f,%.2f' % p for p in pts[1:]) + 'Z'
    return s

def vector(size_dp, vw, vh, body, comment):
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- %s Traced from the Magen Einai logo by tools/make_shield.py. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="%s"\n    android:height="%s"\n'
            '    android:viewportWidth="%.2f"\n    android:viewportHeight="%.2f">\n%s</vector>\n') % (comment, size_dp[0], size_dp[1], vw, vh, body)

def paths(sx, sy, ox, oy, teal=TEAL, dark=DARK):
    out = ''
    for p in d['teal']: out += '    <path android:fillColor="%s" android:pathData="%s" />\n' % (teal, path(p, sx, sy, ox, oy))
    for p in d['dark']: out += '    <path android:fillColor="%s" android:pathData="%s" />\n' % (dark, path(p, sx, sy, ox, oy))
    return out

w, h = x1 - x0, y1 - y0
# brand mark: the shield alone, its own proportions
open(res + '/drawable/brand_shield.xml', 'w').write(vector(('%.1fdp' % (24 * w / h), '24dp'), w, h, paths(1, 1, 0, 0), 'Brand mark: the Magen Einai shield.'))
# launcher: 108 dp canvas, shield 56 dp high centred (farthest corner stays inside the 66 dp safe circle)
H = 56.0; s = H / h; W = w * s; ox = 54 - W / 2; oy = 54 - H / 2 + 1
open(res + '/drawable/ic_launcher_foreground.xml', 'w').write(vector(('108dp', '108dp'), 108, 108, paths(s, s, ox, oy), 'Adaptive icon foreground: the shield, 56 dp high, centred.'))
open(res + '/drawable/ic_launcher_monochrome.xml', 'w').write(vector(('108dp', '108dp'), 108, 108, paths(s, s, ox, oy, '#FFFFFFFF', '#FFFFFFFF'), 'Themed-icon (Android 13+) monochrome layer, alpha only.'))
print('ok', W, H)
