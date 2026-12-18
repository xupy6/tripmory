from PIL import Image, ImageDraw, ImageFont, ImageFilter
from pathlib import Path

OUT = Path('docs/assets')
OUT.mkdir(exist_ok=True)
SRC = Image.open('design/app-icon-source.png').convert('RGBA')

CJK_BOLD = '/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc'
CJK_REG = '/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc'
LATIN_HEAVY = '/usr/share/fonts/truetype/lato/Lato-Heavy.ttf'
LATIN_BOLD = '/usr/share/fonts/truetype/lato/Lato-Bold.ttf'
LATIN_REG = '/usr/share/fonts/truetype/lato/Lato-Regular.ttf'


def font(path, size, index=0):
    return ImageFont.truetype(path, size, index=index)


def cjk(size, bold=True):
    return font(CJK_BOLD if bold else CJK_REG, size, index=2)


def latin(size, weight='bold'):
    return font({'heavy': LATIN_HEAVY, 'bold': LATIN_BOLD, 'regular': LATIN_REG}[weight], size)


def text(target, xy, s, f, fill, anchor='la', spacing=8):
    d = target if isinstance(target, ImageDraw.ImageDraw) else ImageDraw.Draw(target)
    d.text(xy, s, font=f, fill=fill, anchor=anchor, spacing=spacing)


def rrect(im, box, radius, fill, outline=None, width=1):
    layer = Image.new('RGBA', im.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)
    im.alpha_composite(layer)


def shadow_card(im, box, radius, fill, blur=30, offset=(0, 18), alpha=45, outline=None):
    w, h = im.size
    layer = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    sh = (box[0] + offset[0], box[1] + offset[1], box[2] + offset[0], box[3] + offset[1])
    d.rounded_rectangle(sh, radius=radius, fill=(38, 60, 90, alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    im.alpha_composite(layer)
    rrect(im, box, radius, fill, outline=outline, width=1 if outline else 0)


def gradient(w, h, top, bottom):
    im = Image.new('RGB', (w, h), top)
    d = ImageDraw.Draw(im)
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(round(top[i] * (1 - t) + bottom[i] * t) for i in range(3))
        d.line([(0, y), (w, y)], fill=c)
    return im.convert('RGBA')


def background(w, h, top=(255, 251, 245), bottom=(247, 251, 255)):
    im = gradient(w, h, top, bottom)
    blob = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    bd = ImageDraw.Draw(blob)
    bd.ellipse((-180, -220, 620, 620), fill=(151, 196, 235, 86))
    bd.ellipse((w - 420, h - 430, w + 260, h + 320), fill=(246, 199, 184, 96))
    bd.ellipse((w - 260, -260, w + 360, 380), fill=(201, 222, 245, 100))
    blob = blob.filter(ImageFilter.GaussianBlur(80))
    im.alpha_composite(blob)
    dot = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dot)
    for y in range(60, h, 46):
        for x in range(40, w, 46):
            if (x + y) % 3 == 0:
                dd.ellipse((x, y, x + 3, y + 3), fill=(43, 74, 107, 20))
    im.alpha_composite(dot)
    return im


# ---------------- HERO ----------------
W, H = 1600, 900
im = background(W, H)
text(im, (102, 132), 'OPEN SOURCE  ·  ANDROID  ·  LOCAL-FIRST', latin(25, 'heavy'), (74, 106, 140, 235))
text(im, (94, 186), 'TripMory', latin(160, 'heavy'), (47, 76, 108, 255))
text(im, (102, 400), '把旅行，整理成', cjk(66), (38, 60, 86, 255))
text(im, (102, 486), '可以回看的记忆。', cjk(66), (38, 60, 86, 255))
text(im, (104, 614), 'Your camera roll, turned into trips, maps & stories.', latin(31, 'regular'), (81, 104, 128, 255))
pills = ['自动识别行程', '照片地图', 'AI 旅行总结', '朋友圈九图', '年度回顾']
measure = ImageDraw.Draw(im)
x = 102
iy = 704
for p in pills:
    f = cjk(25)
    tw = measure.textlength(p, font=f)
    ww = int(tw + 42)
    rrect(im, (x, iy, x + ww, iy + 52), 26, (255, 255, 255, 210), outline=(203, 219, 235, 255), width=1)
    text(im, (x + 21, iy + 12), p, f, (53, 82, 112, 255))
    x += ww + 12
text(im, (104, 820), 'github.com/xupy6/tripmory', latin(26, 'bold'), (70, 99, 131, 255))
text(im, (W - 104, 820), 'v0.1.0-beta.1  ·  Public Beta', latin(24, 'regular'), (102, 123, 143, 255), anchor='ra')
icon_size = 430
icon = SRC.resize((icon_size, icon_size), Image.LANCZOS)
box = (1020, 200, 1020 + icon_size, 200 + icon_size)
shadow_card(im, box, 84, (255, 255, 255, 0), blur=36, offset=(0, 24), alpha=54)
mask = Image.new('L', (icon_size, icon_size), 0)
ImageDraw.Draw(mask).rounded_rectangle((0, 0, icon_size - 1, icon_size - 1), radius=84, fill=255)
icon.putalpha(mask)
im.alpha_composite(icon, (box[0], box[1]))
tags = [
    ('自动聚合', 'Time + GPS', (1208, 138), (66, 112, 76, 255)),
    ('AI 文案', 'DeepSeek ready', (1114, 660), (120, 82, 140, 255)),
    ('年度回顾', 'Wrapped-style', (1340, 600), (164, 98, 54, 255)),
]
for title, sub, (tx, ty), col in tags:
    tw = max(measure.textlength(title, font=cjk(25)), measure.textlength(sub, font=latin(18, 'regular')))
    ww = int(tw + 42)
    hh = 70
    shadow_card(im, (tx, ty, tx + ww, ty + hh), 22, (255, 255, 255, 240), blur=18, offset=(0, 10), alpha=35)
    rrect(im, (tx + 14, ty + 17, tx + 22, ty + 53), 4, col)
    text(im, (tx + 32, ty + 12), title, cjk(24), (47, 76, 108, 255))
    text(im, (tx + 32, ty + 42), sub, latin(17, 'regular'), (112, 128, 145, 255))
im.convert('RGB').save(OUT / 'promo-hero.png', optimize=True)

# ---------------- FEATURES ----------------
W, H = 1600, 1120
im = background(W, H, top=(255, 252, 247), bottom=(246, 250, 255))
text(im, (100, 84), 'NOT JUST A GALLERY', latin(24, 'heavy'), (86, 114, 144, 255))
text(im, (96, 126), '把相册，变成旅行回忆', cjk(70), (38, 60, 86, 255))
text(im, (100, 242), 'Six things TripMory does quietly in the background — on your device.', latin(28, 'regular'), (82, 105, 129, 255))
ism = 130
ic = SRC.resize((ism, ism), Image.LANCZOS)
m = Image.new('L', (ism, ism), 0)
ImageDraw.Draw(m).rounded_rectangle((0, 0, ism - 1, ism - 1), radius=30, fill=255)
ic.putalpha(m)
im.alpha_composite(ic, (W - 100 - ism, 74))
features = [
    ('01', '自动识别行程', '从拍摄时间与 GPS 自动聚合成旅行，\n不用手动建相册、不用导入导出。', (96, 132, 100)),
    ('02', '照片地图', '真实 GPS 轨迹与照片地图；\n按地点聚焦，把走过的路连起来。', (65, 113, 160)),
    ('03', '本地内容合集', 'ML Kit 离线识别美食、海边、雪景、夜景等\n九类旅行主题，不联网也能整理。', (176, 111, 73)),
    ('04', 'AI 旅行总结', '月度 / 年度总结、单图配文与朋友圈文案；\n可接入你自己的 DeepSeek Key。', (112, 82, 150)),
    ('05', '朋友圈九图', '精选九张、方角九宫格、自然文案；\n一键保存到相册或分享，发圈更方便。', (164, 84, 105)),
    ('06', '年度回顾', '贺卡式分镜与自动播放，\n一张张照片、一段段文字，像年度总结。', (63, 122, 128)),
]
cW, cH = 440, 300
gapX, gapY = 28, 28
startX, startY = 112, 360
for i, (num, title, body, color) in enumerate(features):
    col = i % 3
    row = i // 3
    x0 = startX + col * (cW + gapX)
    y0 = startY + row * (cH + gapY)
    shadow_card(im, (x0, y0, x0 + cW, y0 + cH), 28, (255, 255, 255, 238), blur=24, offset=(0, 14), alpha=30, outline=(227, 236, 245, 255))
    rrect(im, (x0 + 28, y0 + 28, x0 + 88, y0 + 88), 18, color)
    text(im, (x0 + 58, y0 + 36), num, latin(27, 'heavy'), (255, 255, 255, 255), anchor='ma')
    text(im, (x0 + 106, y0 + 36), title, cjk(33), (38, 60, 86, 255))
    text(im, (x0 + 30, y0 + 118), body, cjk(22, bold=False), (91, 108, 127, 255), spacing=12)
    rrect(im, (x0 + 30, y0 + cH - 42, x0 + 30 + 72, y0 + cH - 37), 3, color)
text(im, (112, H - 78), '本地优先  ·  照片不上传  ·  无需注册  ·  开源 MIT', cjk(25), (80, 103, 127, 255))
text(im, (W - 112, H - 76), 'TripMory', latin(30, 'heavy'), (56, 86, 119, 255), anchor='ra')
im.convert('RGB').save(OUT / 'promo-features.png', optimize=True)

# ---------------- ICON ----------------
icon512 = SRC.crop((116, 141, 1130, 1162)).resize((512, 512), Image.LANCZOS)
mask = Image.new('L', (512, 512), 0)
ImageDraw.Draw(mask).rounded_rectangle((0, 0, 511, 511), radius=110, fill=255)
icon512.putalpha(mask)
icon512.save(OUT / 'icon.png')
print('hero/features/icon generated')
