# ফোনে Pydroid বা কম্পিউটারে চালিয়ে "sig" বের করুন, update.json-এ বসান
import hashlib
SECRET = "MRTK-9471-LOCK"          # TKKey.java-এর A[] array-এর সাথে অবশ্যই একই রাখবেন
VERSION = "6.0.2"                  # config.json-এর "v" ফিল্ডের মান, একদম এক রকম হতে হবে
h = hashlib.sha256((SECRET + "::" + VERSION).encode("utf-8")).digest()
print(''.join('%x%x' % ((b & 0xF0) >> 4, b & 0x0F) for b in h[:8]))
