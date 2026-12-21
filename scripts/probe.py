"""SMS ruxsatli sinov ilovasini yig'adi: kodi yo'q, internet ruxsati yo'q, hech narsa qila olmaydi.
TozaTel'ning ogohlantirishini sinash uchun; Release'ga chiqarilmaydi.

Ishlatish: python3 scripts/probe.py chiqish.apk   (ANDROID_HOME va keytool kerak)
"""

import glob
import os
import subprocess
import sys
import tempfile

PACKAGE = "uz.tozatel.probe"
LABEL = "TozaTel sinov (SMS)"
MANIFEST = f"""<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="{PACKAGE}" android:versionCode="1" android:versionName="1.0">
    <uses-permission android:name="android.permission.READ_SMS"/>
    <uses-permission android:name="android.permission.RECEIVE_SMS"/>
    <application android:label="{LABEL}" android:hasCode="false"/>
</manifest>
"""


def build(out):
    home = os.environ["ANDROID_HOME"]
    tools = sorted(glob.glob(f"{home}/build-tools/*"))[-1]
    android_jar = sorted(glob.glob(f"{home}/platforms/*/android.jar"))[-1]
    with tempfile.TemporaryDirectory() as work:
        manifest, raw, aligned, key = (
            os.path.join(work, n) for n in ("AndroidManifest.xml", "raw.apk", "aligned.apk", "key.p12")
        )
        with open(manifest, "w", encoding="utf-8") as f:
            f.write(MANIFEST)
        subprocess.run([f"{tools}/aapt2", "link", "--manifest", manifest, "-I", android_jar, "-o", raw,
                        "--min-sdk-version", "26", "--target-sdk-version", "34"], check=True)
        subprocess.run([f"{tools}/zipalign", "-f", "4", raw, aligned], check=True)
        # Bir martalik kalit: bu ilova yangilanmaydi.
        subprocess.run(["keytool", "-genkeypair", "-keystore", key, "-storetype", "pkcs12", "-alias", "sinov",
                        "-keyalg", "RSA", "-storepass", "sinov123", "-keypass", "sinov123",
                        "-dname", "CN=sinov"], check=True, capture_output=True)
        subprocess.run([f"{tools}/apksigner", "sign", "--ks", key, "--ks-pass", "pass:sinov123",
                        "--v4-signing-enabled", "false", "--out", out, aligned], check=True)


if __name__ == "__main__":
    os.makedirs(os.path.dirname(os.path.abspath(sys.argv[1])), exist_ok=True)
    build(sys.argv[1])
