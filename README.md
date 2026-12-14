# রফিকরাজু ক্যাডেট স্কুল — অনলাইন শিক্ষার্থী ভর্তি ব্যবস্থাপনা অ্যাপ

**রফিকরাজু ক্যাডেট স্কুল (কৈয়াদী বাজার শাখা)**-এর জন্য নির্মিত সম্পূর্ণ বাংলা (হিন্দ শিলিগুড়ি ফন্ট) অ্যান্ড্রয়েড ভর্তি ব্যবস্থাপনা অ্যাপ।

## প্রধান বৈশিষ্ট্য
- **অনুমোদিত গুগল সাইন-ইন:** প্রথম ব্যবহারকারী স্বয়ংক্রিয়ভাবে প্রধান প্রশাসক হিসেবে নিবন্ধিত হন এবং অন্যান্য অনুমোদিত ইমেইল যুক্ত বা বাতিল করতে পারেন।
- **ক্লাউড ডেটাবেজ (Cloud Firestore):** রিয়েল-টাইম সিঙ্ক ও অফলাইন ক্যাশ সমর্থনসহ নিরাপদ ডেটাবেজ।
- **ভর্তি ফর্ম ও শ্রেণি ব্যবস্থাপনা:** প্লে, নার্সারি, কেজি থেকে দশম শ্রেণী পর্যন্ত শ্রেণি নির্বাচন ও ডুপ্লিকেট মোবাইল নম্বর প্রতিরোধ।
- **ড্যাশবোর্ড ও ফিল্টারিং:** ভর্তি সম্ভাবনা, শ্রেণিভিত্তিক ও এলাকাভিত্তিক পরিসংখ্যান এবং শ্রেণি ও এলাকা অনুযায়ী তালিকা ফিল্টার।
- **বাংলা পিডিএফ ও ব্যাকআপ:** প্রোফাইল পিডিএফ এবং ৬-কলাম বিশিষ্ট (সিরিয়াল, নাম, শ্রেণি, বাবার নাম, এলাকা, ফোন নম্বর) তালিকা পিডিএফ ডাউনলোড/শেয়ার এবং JSON ব্যাকআপ/পুনরুদ্ধার।

---

## GitHub ও লোকাল বিল্ড নির্দেশিকা

### ১. GitHub-এ পুশ করা
AI Studio-র সেটিংস মেনু থেকে **Push to GitHub** ব্যবহার করে অথবা Git CLI দিয়ে এই প্রজেক্টটি আপনার GitHub রিপোজিটরিতে পুশ করুন।

> **নোট:** `.gitignore` ফাইলে `.env`, `local.properties`, `.aistudio/`, `.build-outputs/` এবং লোকাল কি-স্টোরগুলো বাদ দেওয়া হয়েছে। তবে `debug.keystore.base64` রিপোজিটরিতে রাখা হয়েছে যাতে GitHub Actions-এ ডিবাগ APK সঠিক Firebase SHA-1 সার্টিফিকেটসহ বিল্ড হতে পারে।

### ২. লোকাল কম্পিউটারে বা Android Studio-তে বিল্ড
রিপোজিটরি ক্লোন করার পর প্রথমবার ডিবাগ কি-স্টোর তৈরি করতে প্রজেক্ট রুটে চালান:

```bash
base64 -d debug.keystore.base64 > debug.keystore
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

### ৩. GitHub Actions CI/CD
`.github/workflows/android-ci.yml` ওয়ার্কফ্লো স্বয়ংক্রিয়ভাবে `main`/`master` ব্রাঞ্চে পুশ বা PR হলে:
1. ইউনিট টেস্ট (`:app:testDebugUnitTest`) চালায়।
2. ডিবাগ APK (`:app:assembleDebug`) তৈরি করে এবং Artifacts থেকে ডাউনলোডের জন্য আপলোড করে।

GitHub-এ `app/google-services.json` এবং `debug.keystore.base64` না থাকলে **Google Sign-In ও Firestore** সচল রাখতে Repository Settings → **Secrets and variables → Actions**-এ নিচের সিক্রেটগুলো যুক্ত করুন:
- `GOOGLE_SERVICES_JSON`: `app/google-services.json` ফাইলের সম্পূর্ণ JSON টেক্সট (অথবা Base64 হিসেবে `GOOGLE_SERVICES_JSON_BASE64`)
- `DEBUG_KEYSTORE_BASE64`: `debug.keystore.base64` ফাইলের টেক্সট (যাতে ডিবাগ APK-র SHA-1 Firebase-এর সাথে মিলে যায়)

রিলিজ APK/AAB তৈরি করতে নিচের তিনটি সিক্রেট যুক্ত করুন এবং ম্যানুয়ালি ওয়ার্কফ্লো চালান বা `v*` ট্যাগ পুশ করুন:
- `UPLOAD_KEYSTORE_BASE64`: আপনার রিলিজ `.jks` ফাইলের Base64 স্ট্রিং (key alias: `upload`)
- `STORE_PASSWORD`: কি-স্টোর পাসওয়ার্ড
- `KEY_PASSWORD`: কি পাসওয়ার্ড

### ৪. Firestore Security Rules পরীক্ষা ও ডিপ্লয়
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
firebase deploy --only firestore:rules
```
