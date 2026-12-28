#!/usr/bin/env python3
"""Genera las imágenes de la ficha de Google Play en los 12 idiomas.

Con el emulador arrancado y el APK de debug instalado:

    python3 fastlane/make_images.py              # captura la app y genera todo
    python3 fastlane/make_images.py --no-capture # reutiliza las capturas de build/play-raw/

Deja en fastlane/metadata/android/<idioma>/images/:
  icon.png (512×512), featureGraphic.jpg (1024×500) y phoneScreenshots/1.jpg a 4.jpg (1080×1920):
  el mando, el resto de botones, el widget y su configuración.
Las dibuja Chrome a partir de HTML, así que no hace falta ninguna librería de imágenes.
"""
import html
import pathlib
import subprocess
import sys
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor

ROOT = pathlib.Path(__file__).resolve().parent.parent
METADATA = ROOT / "fastlane" / "metadata" / "android"
RAW = ROOT / "build" / "play-raw"
WIDGET = ROOT / "app/src/main/res/drawable-nodpi/widget_preview.png"
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
ADB = pathlib.Path.home() / "Library/Android/sdk/platform-tools/adb"
PACKAGE = "com.jonathandelasen.lgremote"

# Idioma de la ficha → idioma de la app al capturar.
# name y tagline van en la imagen destacada; s1 a s4 son título y subtítulo de cada captura.
LOCALES = {
    "en-US": dict(app="en-US", name="Remote for LG TV", tagline="Infrared · No ads · No internet",
                  s1=("The remote for your LG TV", "Uses your phone's infrared, like the real one"),
                  s2=("No ads. No internet.", "Every button: numbers, colours and playback"),
                  s3=("Right on your home screen", "A widget with 8 buttons, without opening the app"),
                  s4=("You choose the buttons", "HDMI 1–4, arrows, numbers… any button you like")),
    "es-ES": dict(app="es-ES", name="Mando para TV LG", tagline="Infrarrojos · Sin anuncios · Sin internet",
                  s1=("El mando de tu tele LG", "Usa los infrarrojos del móvil, como el de verdad"),
                  s2=("Sin anuncios. Sin internet.", "Todos los botones: números, colores y reproducción"),
                  s3=("En tu pantalla de inicio", "Un widget con 8 botones, sin abrir la app"),
                  s4=("Tú eliges los botones", "HDMI 1–4, flechas, números… los que quieras")),
    "fr-FR": dict(app="fr-FR", name="Télécommande TV LG", tagline="Infrarouge · Sans pub · Sans internet",
                  s1=("La télécommande de votre TV LG", "Elle utilise l'infrarouge du téléphone, comme la vraie"),
                  s2=("Sans pub. Sans internet.", "Toutes les touches : chiffres, couleurs et lecture"),
                  s3=("Sur votre écran d'accueil", "Un widget de 8 touches, sans ouvrir l'appli"),
                  s4=("Vous choisissez les touches", "HDMI 1–4, flèches, chiffres… celles que vous voulez")),
    "de-DE": dict(app="de-DE", name="Fernbedienung für LG TV", tagline="Infrarot · Keine Werbung · Kein Internet",
                  s1=("Die Fernbedienung für Ihren LG-Fernseher", "Nutzt das Infrarot Ihres Handys, wie die echte"),
                  s2=("Keine Werbung. Kein Internet.", "Alle Tasten: Zahlen, Farbtasten und Wiedergabe"),
                  s3=("Direkt auf dem Startbildschirm", "Ein Widget mit 8 Tasten, ohne die App zu öffnen"),
                  s4=("Sie wählen die Tasten", "HDMI 1–4, Pfeile, Zahlen… ganz wie Sie möchten")),
    "pt-BR": dict(app="pt-BR", name="Controle para TV LG", tagline="Infravermelho · Sem anúncios · Sem internet",
                  s1=("O controle da sua TV LG", "Usa o infravermelho do celular, como o de verdade"),
                  s2=("Sem anúncios. Sem internet.", "Todos os botões: números, cores e reprodução"),
                  s3=("Direto na tela inicial", "Um widget com 8 botões, sem abrir o app"),
                  s4=("Você escolhe os botões", "HDMI 1–4, setas, números… os que você quiser")),
    "it-IT": dict(app="it-IT", name="Telecomando TV LG", tagline="Infrarossi · Senza pubblicità · Senza internet",
                  s1=("Il telecomando della tua TV LG", "Usa gli infrarossi del telefono, come quello vero"),
                  s2=("Niente pubblicità. Niente internet.", "Tutti i tasti: numeri, colori e riproduzione"),
                  s3=("Nella tua schermata Home", "Un widget con 8 tasti, senza aprire l'app"),
                  s4=("I tasti li scegli tu", "HDMI 1–4, frecce, numeri… quelli che vuoi")),
    "ru-RU": dict(app="ru-RU", name="Пульт для телевизора LG", tagline="Инфракрасный · Без рекламы · Без интернета",
                  s1=("Пульт для вашего телевизора LG", "Работает через ИК-передатчик телефона, как настоящий"),
                  s2=("Без рекламы. Без интернета.", "Все кнопки: цифры, цветные и воспроизведение"),
                  s3=("Прямо на главном экране", "Виджет с 8 кнопками, без запуска приложения"),
                  s4=("Кнопки выбираете вы", "HDMI 1–4, стрелки, цифры… любые")),
    "ja-JP": dict(app="ja-JP", name="LGテレビ用リモコン", tagline="赤外線 · 広告なし · ネット不要",
                  s1=("LGテレビのリモコンをスマホに", "本物のリモコンと同じく赤外線で操作"),
                  s2=("広告なし。ネット不要。", "数字、カラーボタン、再生まで全ボタン"),
                  s3=("ホーム画面からすぐ操作", "アプリを開かずに使える8ボタンのウィジェット"),
                  s4=("ボタンは自由に選べる", "HDMI 1～4、十字キー、数字など")),
    "zh-CN": dict(app="zh-CN", name="LG电视遥控器", tagline="红外 · 无广告 · 无需联网",
                  s1=("你的LG电视遥控器", "像原装遥控器一样，使用手机红外"),
                  s2=("无广告，无需联网", "所有按键：数字、彩色键和播放控制"),
                  s3=("就在主屏幕上", "8个按键的小部件，无需打开应用"),
                  s4=("按键由你选择", "HDMI 1–4、方向键、数字键……随你搭配")),
    "hi-IN": dict(app="hi-IN", name="LG TV रिमोट", tagline="इन्फ्रारेड · न विज्ञापन · न इंटरनेट",
                  s1=("आपके LG TV का रिमोट", "असली रिमोट की तरह फ़ोन के इन्फ्रारेड से चलता है"),
                  s2=("न विज्ञापन, न इंटरनेट", "हर बटन: अंक, रंगीन बटन और प्लेबैक"),
                  s3=("सीधे आपकी होम स्क्रीन पर", "8 बटन वाला विजेट, ऐप खोले बिना"),
                  s4=("बटन आप चुनें", "HDMI 1–4, तीर, अंक… जो चाहें")),
    "ar": dict(app="ar", name="ريموت لتلفزيون LG", tagline="أشعة تحت الحمراء · بلا إعلانات · بلا إنترنت",
               s1=("ريموت تلفزيون LG في هاتفك", "يعمل بالأشعة تحت الحمراء، مثل الريموت الحقيقي"),
               s2=("بلا إعلانات. بلا إنترنت.", "كل الأزرار: الأرقام والألوان والتشغيل"),
               s3=("على شاشتك الرئيسية", "أداة فيها 8 أزرار، دون فتح التطبيق"),
               s4=("أنت تختار الأزرار", "HDMI 1–4 والأسهم والأرقام… ما تشاء منها")),
    "id": dict(app="id-ID", name="Remote TV LG", tagline="Inframerah · Tanpa iklan · Tanpa internet",
               s1=("Remote untuk TV LG Anda", "Pakai inframerah ponsel, seperti remote aslinya"),
               s2=("Tanpa iklan. Tanpa internet.", "Semua tombol: angka, warna, dan pemutaran"),
               s3=("Langsung di layar utama", "Widget dengan 8 tombol, tanpa membuka aplikasi"),
               s4=("Anda yang memilih tombolnya", "HDMI 1–4, panah, angka… sesuka Anda")),
}

# Capturas del emulador: 1280×2856. La barra de estado (con los iconos del emulador) se tapa con una limpia.
RAW_W, RAW_H, STATUS_H = 1280, 2856, 150

# El mismo dibujo que ic_launcher_foreground.xml, sobre el fondo de icon_background.
ICON_SVG = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="100%" height="100%">
<rect x="-10" y="-10" width="128" height="128" fill="#3D5AFE"/>
<path fill="#FFF" d="M50,26h8a8,8 0,0 1,8 8v40a8,8 0,0 1,-8 8h-8a8,8 0,0 1,-8 -8v-40a8,8 0,0 1,8 -8z"/>
<path fill="#D93B3B" d="M49.5,35a4.5,4.5 0,1 0,9 0a4.5,4.5 0,1 0,-9 0z"/>
<path fill="#3D5AFE" d="M47,51a7,7 0,1 0,14 0a7,7 0,1 0,-14 0z"/>
<path fill="#3D5AFE" d="M46,66a2,2 0,1 0,4 0a2,2 0,1 0,-4 0zM52,66a2,2 0,1 0,4 0a2,2 0,1 0,-4 0zM58,66a2,2 0,1 0,4 0a2,2 0,1 0,-4 0zM46,73a2,2 0,1 0,4 0a2,2 0,1 0,-4 0zM52,73a2,2 0,1 0,4 0a2,2 0,1 0,-4 0zM58,73a2,2 0,1 0,4 0a2,2 0,1 0,-4 0z"/>
</svg>"""
ICON_VIEWBOX = "10.5 10.5 87 87"  # el mismo encuadre que docs/icon.png

FONTS = ('-apple-system, "SF Pro Display", "Helvetica Neue", "Hiragino Sans", "PingFang SC", '
         '"Kohinoor Devanagari", "SF Arabic", "Geeza Pro", sans-serif')

BASE_CSS = f"""
html, body {{ margin: 0; overflow: hidden; }}
body {{ font-family: {FONTS}; color: #fff; position: relative;
       background: linear-gradient(160deg, #5872FF 0%, #3D5AFE 42%, #2B41D2 100%); }}
.phone {{ position: absolute; background: #0A0B0D; padding: var(--bezel); border-radius: var(--outer);
          box-shadow: 0 40px 90px rgba(8, 16, 80, .45), inset 0 0 0 3px #2B2E35; }}
.screen {{ position: relative; overflow: hidden; border-radius: var(--inner); background: #111316;
           width: var(--sw); height: var(--sh); }}
.screen img {{ width: 100%; display: block; }}
.status {{ position: absolute; top: 0; left: 0; right: 0; height: var(--st); background: #111316;
           display: flex; align-items: center; justify-content: space-between;
           padding: 0 calc(var(--sw) * .075); font-weight: 600; font-size: calc(var(--st) * .36);
           direction: ltr; font-family: "SF Pro Text", -apple-system, sans-serif; color: #E8EAED; }}
.home {{ background: linear-gradient(170deg, #B9C6FF 0%, #7D8CE8 45%, #38408F 100%); }}
.home .status {{ background: none; }}
.home .clock {{ font: 300 calc(var(--sw) * .21)/1 "SF Pro Display", -apple-system, sans-serif; direction: ltr;
                text-align: center; padding: calc(var(--sw) * .2) 0 calc(var(--sw) * .13); }}
.home img {{ width: 91%; margin: 0 auto; filter: drop-shadow(0 14px 26px rgba(8, 16, 80, .35)); }}
.status svg {{ height: calc(var(--st) * .3); fill: #E8EAED; margin-left: calc(var(--st) * .12); }}
"""

STATUS_ICONS = """<span>12:00</span><span>
<svg viewBox="0 0 20 16"><path d="M10 15.5 0 4.2a14.5 14.5 0 0 1 20 0z"/></svg>
<svg viewBox="0 0 16 16"><path d="M16 0v16H0z"/></svg>
<svg viewBox="0 0 28 16"><rect x="0" y="1" width="24" height="14" rx="3.5"/><rect x="25" y="5" width="3" height="6" rx="1"/></svg>
</span>"""


def phone(img: pathlib.Path, width: int, style: str) -> str:
    """Un móvil de `width` px de ancho con la captura dentro, colocado con `style`."""
    bezel = round(width * 0.024)
    sw = width - 2 * bezel
    scale = sw / RAW_W
    return (f'<div class="phone" style="--bezel:{bezel}px; --outer:{round(width * .125)}px; '
            f'--inner:{round(width * .125) - bezel}px; --sw:{sw}px; --sh:{round(RAW_H * scale)}px; '
            f'--st:{round(STATUS_H * scale)}px; {style}">'
            f'<div class="screen"><img src="{img.as_uri()}"><div class="status">{STATUS_ICONS}</div></div></div>')


def home(width: int) -> str:
    """Un móvil con el widget en la pantalla de inicio. El widget es la captura de verdad; el fondo es liso
    para que no salgan iconos de otras marcas."""
    page = phone(WIDGET, width, "position: relative; flex-shrink: 0")
    return page.replace('class="screen"', 'class="screen home"').replace(
        f'<img src="{WIDGET.as_uri()}">', f'<div class="clock">12:00</div><img src="{WIDGET.as_uri()}">')


def lang_attrs(locale: str) -> str:
    lang = locale.split("-")[0]
    return f'lang="{lang}" dir="{"rtl" if lang == "ar" else "ltr"}"'


def screenshot_html(locale: str, n: int) -> str:
    title, sub = LOCALES[locale][f"s{n}"]
    img = RAW / f"{locale}-{n}.png"
    cap = f'<div class="cap"><h1>{html.escape(title)}</h1><p>{html.escape(sub)}</p></div>'
    device = home(760) if n == 3 else phone(img, 760, "position: relative; flex-shrink: 0")
    stage = f'<div class="stage">{device}</div>'
    # Texto arriba y el móvil sale por abajo. La 2, al revés, para que se vea la parte de abajo del mando.
    # El móvil no cabe entero: con flex-end, lo que sobra se sale por arriba.
    top = n != 2
    body = cap + stage if top else stage + cap
    return f"""<!doctype html><html {lang_attrs(locale)}><head><meta charset="utf-8"><style>{BASE_CSS}
body {{ width: 1080px; height: 1920px; display: flex; flex-direction: column; }}
.cap {{ padding: {"120px 70px 0" if top else "0 70px 120px"}; text-align: center; }}
.stage {{ flex: 1; min-height: 0; display: flex; flex-direction: column; align-items: center;
          justify-content: {"flex-start" if top else "flex-end"}; {"margin-top" if top else "margin-bottom"}: 80px; }}
h1 {{ font-size: 82px; line-height: 1.1; font-weight: 800; letter-spacing: -1px; margin: 0 0 28px;
      text-wrap: balance; word-break: auto-phrase; }}
p {{ font-size: 42px; line-height: 1.3; margin: 0; opacity: .9; font-weight: 500;
     text-wrap: balance; word-break: auto-phrase; }}
</style></head><body>{body}</body></html>"""


def feature_html(locale: str) -> str:
    d = LOCALES[locale]
    img = RAW / f"{locale}-1.png"
    # Si el lema no cabe en una línea, que se parta entre «·» y no a mitad de «Sin anuncios».
    tagline = " · ".join(f'<span style="white-space: nowrap">{html.escape(t)}</span>'
                         for t in d["tagline"].split(" · "))
    return f"""<!doctype html><html {lang_attrs(locale)}><head><meta charset="utf-8"><style>{BASE_CSS}
body {{ width: 1024px; height: 500px; }}
.text {{ position: absolute; inset-inline-start: 76px; top: 0; bottom: 0; width: 530px;
         display: flex; flex-direction: column; justify-content: center; }}
.icon {{ width: 116px; height: 116px; border-radius: 28px; overflow: hidden;
         box-shadow: 0 12px 30px rgba(8, 16, 80, .35), 0 0 0 2px rgba(255, 255, 255, .25); }}
h1 {{ font-size: 56px; line-height: 1.08; font-weight: 800; letter-spacing: -.5px; margin: 30px 0 14px;
      text-wrap: balance; word-break: auto-phrase; }}
p {{ font-size: 26px; line-height: 1.3; margin: 0; opacity: .92; font-weight: 500; text-wrap: balance; }}
</style></head><body>
<div class="text"><div class="icon">{ICON_SVG.format(vb=ICON_VIEWBOX)}</div>
<h1>{html.escape(d["name"])}</h1><p>{tagline}</p></div>
{phone(img, 300, "inset-inline-end: 84px; top: 52px")}
</body></html>"""


def icon_html() -> str:
    # Cuadrado a sangre: Google Play redondea las esquinas por su cuenta. Play lo pide con canal alfa,
    # y Chrome solo lo guarda si hay algún píxel transparente: se lo dan las esquinas (que Play recorta).
    return f"""<!doctype html><html><head><meta charset="utf-8"><style>
html, body {{ margin: 0; width: 512px; height: 512px; overflow: hidden; background: transparent; }}
div {{ width: 512px; height: 512px; border-radius: 3px; overflow: hidden; }}
svg {{ display: block; }}</style></head><body><div>{ICON_SVG.format(vb=ICON_VIEWBOX)}</div></body></html>"""


def render(page: str, out: pathlib.Path, w: int, h: int, jpeg: bool = True) -> None:
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        src = pathlib.Path(tmp) / "page.html"
        png = pathlib.Path(tmp) / "shot.png"
        src.write_text(page)
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--hide-scrollbars",
                        "--force-device-scale-factor=1", "--allow-file-access-from-files",
                        f"--window-size={w},{h}", "--default-background-color=00000000",
                        f"--screenshot={png}", src.as_uri()],
                       check=True, capture_output=True)
        if jpeg:  # Play no admite transparencia en capturas ni imagen destacada.
            subprocess.run(["sips", "-s", "format", "jpeg", "-s", "formatOptions", "92",
                            str(png), "--out", str(out)], check=True, capture_output=True)
        else:
            png.replace(out)


def adb(*args: str) -> bytes:
    return subprocess.run([str(ADB), *args], check=True, capture_output=True).stdout


def capture() -> None:
    RAW.mkdir(parents=True, exist_ok=True)
    adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
    for loc, d in LOCALES.items():
        adb("shell", "cmd", "locale", "set-app-locales", PACKAGE, "--locales", d["app"])
        adb("shell", "am", "force-stop", PACKAGE)
        adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity", "--ez", "screenshot", "true")
        time.sleep(2.5)
        (RAW / f"{loc}-1.png").write_bytes(adb("exec-out", "screencap", "-p"))
        adb("shell", "input", "swipe", "640", "2400", "640", "500", "400")
        time.sleep(1.5)
        (RAW / f"{loc}-2.png").write_bytes(adb("exec-out", "screencap", "-p"))
        # La pantalla de configurar el widget, sin tener que colocarlo: con cualquier número salen los de fábrica.
        adb("shell", "am", "start", "-W", "-n", f"{PACKAGE}/.widget.WidgetConfigActivity", "--ei", "appWidgetId", "1")
        time.sleep(1.5)
        (RAW / f"{loc}-4.png").write_bytes(adb("exec-out", "screencap", "-p"))
        print("capturado", loc)
    adb("shell", "cmd", "locale", "set-app-locales", PACKAGE, "--locales", "")


def generate(loc: str) -> str:
    images = METADATA / loc / "images"
    for n in (1, 2, 3, 4):
        render(screenshot_html(loc, n), images / "phoneScreenshots" / f"{n}.jpg", 1080, 1920)
    render(feature_html(loc), images / "featureGraphic.jpg", 1024, 500)
    render(icon_html(), images / "icon.png", 512, 512, jpeg=False)
    return loc


def main() -> None:
    if "--no-capture" not in sys.argv:
        capture()
    # De tres en tres: cada imagen es un Chrome, y con más se ahoga el Mac.
    with ThreadPoolExecutor(3) as pool:
        for loc in pool.map(generate, LOCALES):
            print("generado", loc)


if __name__ == "__main__":
    main()
