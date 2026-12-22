"""python componi.py <folder of the renders> <assets/dashboard>: turns them into the app's pictures."""
import sys
from pathlib import Path
from PIL import Image

source, target = map(Path, sys.argv[1:])
for png in sorted(source.glob('*-plancia.png')) + sorted(source.glob('*-volante.png')):
    picture = Image.open(png)
    if png.stem == 'auto-volante':
        continue
    if png.stem == 'auto-plancia':
        picture = picture.crop(picture.getbbox())
        png = Path('auto.png')
        picture.thumbnail((260, 260), Image.LANCZOS)
    picture.save(target / f'{png.stem}.webp', quality=88, alpha_quality=95, method=6)
    print(png.stem, picture.size, (target / f'{png.stem}.webp').stat().st_size // 1024, 'KB')
