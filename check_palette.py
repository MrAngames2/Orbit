from pathlib import Path
import sys
code=Path('assets/Orbit.plugin').read_text()
compile(code,'Orbit.plugin','exec')
exec(code[code.index('import re'):code.index('from base_plugin')]+code[code.index('def palette'):code.index('class OrbitPalette')])
lines=Path(sys.argv[1]).read_text().splitlines()
for tone in ['becaff','bdf7ed','dddddd','f7bdd8']:
 values=dict(s.split('=') for s in render(lines,tone))
 assert len(values)>500
 assert all(-2**31<=int(n)<2**31 for n in values.values())
 assert int(values['chat_outBubble'])&0xffffff==int(tone,16)
 print(tone,len(values),values['chat_wallpaper'])
print('unmapped',set(l.split('=')[0] for l in lines if '=' in l)-values.keys())
