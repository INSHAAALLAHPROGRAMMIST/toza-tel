"""Emulyatorda APK'ni haqiqatan ishlatib ko'radi: o'rnatadi, chiqindi yaratadi,
tozalaydi va kerakli fayllar o'chib, qolganlari joyida turganini tekshiradi.

Ishlatish: python3 scripts/smoke.py TozaTel.apk ekranlar_papkasi
"""

import glob
import os
import re
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

PKG = "uz.tozatel.app"
APK, SHOTS = sys.argv[1], sys.argv[2]


def adb(*args, check=True):
    res = subprocess.run(["adb", *args], capture_output=True)
    if check and res.returncode:
        raise SystemExit(f"adb {' '.join(args)}: {res.stderr.decode(errors='replace')}")
    return res.stdout.decode(errors="replace")


def sh(command, check=True):
    return adb("shell", command, check=check)


def nodes():
    sh("uiautomator dump /sdcard/window.xml", check=False)
    xml = sh("cat /sdcard/window.xml", check=False)
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return []
    return [n.attrib for n in root.iter("node")]


def find(text, scroll=True, timeout=60):
    """Matni berilgan so'z bilan boshlanadigan elementning markazi."""
    end = time.time() + timeout
    while time.time() < end:
        found = nodes()
        for node in found:
            # Tizimning "javob bermayapti" oynasi sekin emulyatorda chiqib qoladi.
            if node.get("text") == "Wait":
                tap_node(node)
                break
        else:
            for node in found:
                if node.get("text", "").startswith(text):
                    return node
            if scroll:
                sh("input swipe 500 1600 500 900 300")
        time.sleep(2)
    screenshot("xato")
    raise SystemExit(f"Ekranda topilmadi: {text!r}")


def tap_node(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node["bounds"]))
    sh(f"input tap {(left + right) // 2} {(top + bottom) // 2}")
    time.sleep(1.5)


def tap(text, **kwargs):
    tap_node(find(text, **kwargs))


def screenshot(name):
    data = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout
    with open(os.path.join(SHOTS, f"{name}.png"), "wb") as f:
        f.write(data)


def exists(path):
    return sh(f"[ -e '{path}' ] && echo ha || echo yoq").strip() == "ha"


def install_probe():
    """SMS ruxsatli, kodsiz sinov ilovasini yig'ib o'rnatadi ("Play Market" deb yozdirib)."""
    home = os.environ["ANDROID_HOME"]
    tools = sorted(glob.glob(f"{home}/build-tools/*"))[-1]
    android_jar = sorted(glob.glob(f"{home}/platforms/*/android.jar"))[-1]
    work = tempfile.mkdtemp()
    manifest, raw, apk, key = (os.path.join(work, n) for n in ("AndroidManifest.xml", "raw.apk", "probe.apk", "key.p12"))
    with open(manifest, "w") as f:
        f.write(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="uz.tozatel.probe">'
            '<uses-permission android:name="android.permission.READ_SMS"/>'
            '<uses-permission android:name="android.permission.RECEIVE_SMS"/>'
            '<application android:label="sms-sinov" android:hasCode="false"/></manifest>'
        )
    subprocess.run([f"{tools}/aapt2", "link", "--manifest", manifest, "-I", android_jar, "-o", raw,
                    "--min-sdk-version", "26", "--target-sdk-version", "34"], check=True)
    subprocess.run(["keytool", "-genkeypair", "-keystore", key, "-storetype", "pkcs12", "-alias", "sinov",
                    "-keyalg", "RSA", "-storepass", "sinov123", "-keypass", "sinov123",
                    "-dname", "CN=sinov"], check=True, capture_output=True)
    aligned = os.path.join(work, "aligned.apk")
    subprocess.run([f"{tools}/zipalign", "-f", "4", raw, aligned], check=True)
    subprocess.run([f"{tools}/apksigner", "sign", "--ks", key, "--ks-pass", "pass:sinov123",
                    "--out", apk, aligned], check=True)
    adb("install", "-i", "com.android.vending", apk)
    sh("pm grant uz.tozatel.probe android.permission.READ_SMS")


def check_source_and_sms(api):
    """Bosh sahifada SMS huquqi va o'rnatilish manbasi ko'rinishini tekshiradi."""
    find("sms-sinov")
    find("SMS o'qiy oladi")
    # Android 11+ haqiqiy boshlovchini (ADB) aytadi: "Play Market" degan yozuvga ishonilmaydi.
    find("Manbasi noma'lum" if api >= 30 else "Play Market'dan")
    screenshot("9-sms-va-manba")


def check_cache_list():
    """Kesh ro'yxatidan ilova sozlamalari ochilishini tekshiradi."""
    find("Jami kesh")
    # Toza emulyatorda katta kesh bo'lmasligi mumkin (Android 10 da shunday).
    node = find(("Ochish", "1 MB dan katta"))
    if node["text"] != "Ochish":
        screenshot("8-kesh-royxati")
        return
    tap_node(node)
    time.sleep(3)
    if not any(n.get("package") == "com.android.settings" for n in nodes()):
        screenshot("xato")
        raise SystemExit("Ilova sozlamalari ochilmadi")
    screenshot("7-ilova-sozlamalari")
    sh("input keyevent BACK")
    time.sleep(3)
    screenshot("8-kesh-royxati")


def check_cache_dialog():
    """Tizimning kesh oynasi haqiqatan ochilishini va natija ilovaga qaytishini tekshiradi."""
    tap("Keshni tizim orqali tozalash")
    end = time.time() + 30
    while time.time() < end:
        buttons = [n for n in nodes() if n.get("package") != PKG and n.get("text", "").lower() == "clear"]
        if buttons:
            screenshot("6-kesh-oynasi")
            tap_node(buttons[0])
            find("Kesh tozalandi")
            return
        time.sleep(2)
    screenshot("xato")
    texts = [(n.get("package"), n.get("text")) for n in nodes() if n.get("text")]
    raise SystemExit(f"Tizimning kesh oynasi chiqmadi. Ekranda: {texts}")


def main():
    os.makedirs(SHOTS, exist_ok=True)
    api = int(sh("getprop ro.build.version.sdk").strip())
    adb("install", "-r", APK)
    if api >= 30:
        sh(f"appops set {PKG} MANAGE_EXTERNAL_STORAGE allow")
    else:
        sh(f"pm grant {PKG} android.permission.READ_EXTERNAL_STORAGE")
        sh(f"pm grant {PKG} android.permission.WRITE_EXTERNAL_STORAGE")
    sh(f"appops set {PKG} GET_USAGE_STATS allow")

    junk = [
        "/sdcard/Download/eski.tmp",
        "/sdcard/Download/eski.log",
        "/sdcard/Pictures/.thumbnails/1.jpg",
    ]
    keep = ["/sdcard/Download/muhim.txt", "/sdcard/Pictures/rasm.jpg"]
    sh("mkdir -p /sdcard/Download /sdcard/Pictures/.thumbnails")
    for path in junk + keep:
        sh(f"echo sinov > {path}")
        sh(f"touch -d 2020-01-01T00:00:00 {path}")
    sh("dd if=/dev/zero of=/sdcard/Download/katta.bin bs=1048576 count=60")

    install_probe()

    adb("logcat", "-c")
    sh(f"am start -W -n {PKG}/.MainActivity")
    find("Telefon xotirasi")
    screenshot("1-bosh-sahifa")
    check_source_and_sms(api)

    tap("Tozalash", scroll=False)
    tap("Tekshirish")
    find("Vaqtinchalik fayllar")
    screenshot("2-tozalash")
    tap("O'chirish:")
    screenshot("3-tasdiq")
    tap("Ha, o'chirilsin", scroll=False)
    time.sleep(3)

    left = [p for p in junk if exists(p)]
    lost = [p for p in keep + ["/sdcard/Download/katta.bin"] if not exists(p)]
    if left or lost:
        screenshot("xato")
        raise SystemExit(f"O'chmay qoldi: {left}; noto'g'ri o'chdi: {lost}")

    check_cache_list()
    if api >= 30:
        check_cache_dialog()

    tap("Dasturlar", scroll=False)
    find("Qidirish")
    # Toza emulyatorda faqat tizim ilovalari bor: ro'yxat shular bilan tekshiriladi.
    tap("Tizim ilovalari", scroll=False)
    find("Sozlamalar")
    screenshot("4-dasturlar")

    tap("Katta fayllar", scroll=False)
    find("katta.bin")
    screenshot("5-katta-fayllar")

    crashes = adb("logcat", "-d", "-b", "crash")
    if PKG in crashes:
        raise SystemExit(f"Ilova yiqildi:\n{crashes}")
    print("Hammasi joyida: chiqindi o'chdi, boshqa fayllar saqlandi, ilova yiqilmadi.")


if __name__ == "__main__":
    main()
