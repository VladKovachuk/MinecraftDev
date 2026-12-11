"""Pixel art studies for SmokeMod's nicotine HUD. Run with Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).parent
S = 32
INK = '#211b20'
BRONZE = '#6b4a37'
COPPER = '#b77a4c'
GOLD = '#e7b770'
DIM = '#514d50'
SMOKE = '#d7c9b5'
EMBER = '#ffb05b'
HOT = '#ffe2a0'


def canvas():
    im = Image.new('RGBA', (S, S))
    return im, ImageDraw.Draw(im)


def jar(level):
    im, d = canvas()
    # Stopper and neck; silhouette reads as a small sealed smoke jar.
    d.rectangle((12, 2, 19, 3), fill=INK)
    d.rectangle((13, 2, 18, 3), fill=GOLD)
    d.rectangle((11, 4, 20, 6), fill=INK)
    d.rectangle((12, 4, 19, 5), fill=COPPER)
    d.rectangle((12, 7, 19, 8), fill=BRONZE)
    d.rectangle((8, 9, 23, 27), fill=INK)
    d.rectangle((9, 10, 22, 26), fill='#85776b')
    d.rectangle((10, 11, 21, 25), fill='#302f32')
    d.rectangle((10, 11, 10, 18), fill='#b3a69a')
    d.rectangle((9, 28, 22, 29), fill=INK)
    d.rectangle((11, 28, 20, 28), fill=COPPER)
    if level:
        top = 25 - round(level / 100 * 14)
        d.rectangle((11, top, 20, 25), fill='#8b8075')
        d.rectangle((12, top + 2, 19, 24), fill='#b4a99a')
        d.line((13, top + 1, 17, top + 1), fill=SMOKE)
        d.point((18, top + 3), fill=HOT)
        if level >= 50:
            d.line((13, top + 5, 16, top + 5), fill='#e5d9c5')
        if level >= 100:
            d.point((19, 14), fill=HOT)
    d.line((10, 11, 10, 16), fill='#ded5c8')
    return im


def coal(level):
    im, d = canvas()
    # Dark coal in a square copper gauge; the orange heart expands outward.
    d.rectangle((8, 4, 23, 5), fill=INK)
    d.rectangle((6, 6, 25, 25), fill=INK)
    d.rectangle((7, 7, 24, 24), fill=BRONZE)
    d.rectangle((8, 8, 23, 23), fill='#373039')
    d.rectangle((10, 9, 21, 21), fill='#24232a')
    d.line((9, 7, 22, 7), fill=COPPER)
    d.line((7, 9, 7, 21), fill=COPPER)
    d.line((9, 24, 22, 24), fill='#886343')
    d.rectangle((9, 26, 22, 27), fill=INK)
    d.rectangle((10, 26, 21, 26), fill=GOLD)
    d.point((10, 10), fill='#696067')
    d.point((21, 11), fill='#696067')
    d.point((19, 20), fill='#696067')
    if level >= 50:
        d.rectangle((12, 12, 19, 19), fill='#aa4e32')
        d.rectangle((13, 13, 18, 18), fill='#e6783c')
        d.rectangle((14, 14, 17, 17), fill=EMBER)
        d.rectangle((15, 15, 16, 16), fill=HOT)
    if level >= 100:
        for box in ((10, 10, 12, 12), (19, 10, 21, 12), (10, 19, 12, 21), (19, 19, 21, 21)):
            d.rectangle(box, fill='#bd6236')
        d.line((11, 15, 12, 15), fill=EMBER)
        d.line((19, 16, 20, 16), fill=EMBER)
        d.line((15, 10, 17, 10), fill=HOT)
    return im


def spiral(level):
    im, d = canvas()
    # A smoke curl appears one turn at a time inside a carved stone frame.
    d.rectangle((9, 3, 22, 4), fill=INK)
    d.rectangle((6, 5, 25, 25), fill=INK)
    d.rectangle((7, 6, 24, 24), fill='#77736c')
    d.rectangle((8, 7, 23, 23), fill='#2f3134')
    d.line((9, 6, 22, 6), fill='#b4a89a')
    d.line((7, 8, 7, 22), fill='#ada194')
    d.rectangle((10, 26, 21, 27), fill=INK)
    d.rectangle((11, 26, 20, 26), fill=COPPER)
    d.point((10, 10), fill=DIM)
    d.point((21, 20), fill=DIM)
    if level >= 50:
        d.line((16, 22, 12, 22, 10, 20, 10, 17, 12, 15), fill='#888c8c', width=2)
        d.line((12, 15, 16, 15, 18, 17), fill=SMOKE, width=2)
    if level >= 100:
        d.line((18, 17, 18, 19, 16, 20, 14, 19), fill=HOT, width=2)
        d.line((13, 14, 12, 12, 14, 10, 18, 10, 20, 12), fill='#c4bbb0', width=2)
        d.point((20, 11), fill=HOT)
    return im


def font(size, bold=False):
    base = 'C:/Windows/Fonts/'
    name = 'segoeuib.ttf' if bold else 'segoeui.ttf'
    return ImageFont.truetype(base + name, size)


def make_preview():
    scale = 5
    width, height = 1200, 855
    preview = Image.new('RGB', (width, height), '#191d22')
    p = ImageDraw.Draw(preview)
    p.rectangle((0, 0, width, 9), fill=GOLD)
    p.text((48, 34), 'SMOKEMOD  /  HUD CONCEPTS', font=font(32, True), fill='#f0e7db')
    p.text((48, 87), 'Индикатор никотина  •  пиксельная сетка 32 × 32', font=font(20), fill='#a8aaa9')
    rows = [
        ('01', 'ДЫМ В БАНКЕ', 'Сосуд наполняется дымом снизу вверх.', jar),
        ('02', 'ТЛЕЮЩИЙ УГОЛЬ', 'В центре разгорается жар, затем светятся края.', coal),
        ('03', 'ДЫМНАЯ СПИРАЛЬ', 'Дым закручивается внутри рамки.', spiral),
    ]
    for index, (num, title, subtitle, fn) in enumerate(rows):
        y = 145 + index * 225
        p.rounded_rectangle((42, y, 1158, y + 208), radius=12, fill='#262b30', outline='#42464b', width=2)
        p.text((64, y + 28), num, font=font(20, True), fill=GOLD)
        p.text((109, y + 18), title, font=font(25, True), fill='#f1e9df')
        p.text((109, y + 59), subtitle, font=font(17), fill='#adb3b4')
        for j, value in enumerate((0, 50, 100)):
            x = 450 + j * 222
            p.rectangle((x - 2, y + 10, x + 202, y + 195), fill='#1b2025')
            icon = fn(value).resize((S * scale, S * scale), Image.Resampling.NEAREST)
            preview.paste(icon, (x + 20, y + 8), icon)
            p.text((x + 100, y + 182), f'{value}%', font=font(20, True), fill='#e9e3d8', anchor='mm')
    p.text((48, 838), 'Эскизы: 32 × 32 px. Перед установкой в HUD нужно согласовать размер и положение процента.', font=font(16), fill='#8d9295', anchor='ls')
    preview.save(OUT / 'hud_concepts.png')
    for name, fn in [('jar', jar), ('coal', coal), ('spiral', spiral)]:
        for value in (0, 50, 100):
            fn(value).save(OUT / f'{name}_{value}.png')


if __name__ == '__main__':
    make_preview()
