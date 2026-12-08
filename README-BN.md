# GAZI STORE SMART PRINT — Android প্রজেক্ট

## এই সংস্করণে যা আছে
- Text Print: বাংলা/ইংরেজি লেখা bitmap হিসেবে 58mm প্রিন্ট
- Quick Billing: পণ্য, পরিমাণ, একক দাম, স্বয়ংক্রিয় মোট ও ডিসকাউন্ট
- Receipt Print: ক্যাশ মেমো bitmap প্রিন্ট
- Token Print: অপারেটরভিত্তিক প্যাকেজ একবার সেভ; পরে শুধু PIN বসিয়ে প্রিন্ট
- Settings: দোকানের নাম, ঠিকানা, ফুটার ও paired Bluetooth printer নির্বাচন
- ESC/POS raster image printing

## গুরুত্বপূর্ণ সীমাবদ্ধতা
1. এটি প্রথম MVP সোর্স প্রজেক্ট; এখানে তৈরি APK বা বাস্তব প্রিন্টার পরীক্ষার দাবি করা হচ্ছে না।
2. Bluetooth printer আগে Android Bluetooth Settings থেকে Pair করতে হবে।
3. 58mm প্রিন্টারের printable width/ডট সংখ্যা মডেলভেদে আলাদা হতে পারে। এই সংস্করণ 384-dot width ধরে।
4. বাংলা অক্ষর bitmap হিসেবে পাঠানো হয়। ফোনের Android বাংলা ফন্টের ওপর চূড়ান্ত ফল নির্ভর করবে।
5. কিছু ESC/POS প্রিন্টার `GS v 0` raster command সমর্থন নাও করতে পারে; এমন হলে printer-specific command adjustment লাগবে।
6. PIN কোড প্রিন্ট হলে অ্যাপ স্বয়ংক্রিয়ভাবে Used তালিকা রাখে না—এই MVP-তে সেটি পরের উন্নয়ন ধাপ। PIN পুনরায় বিক্রি এড়াতে হাতে যাচাই করুন।
7. Token package ও দোকানের সেটিংস ফোনের local SharedPreferences-এ থাকে। অ্যাপ ডেটা মুছে ফেললে তথ্য মুছে যাবে; তাই গুরুত্বপূর্ণ তথ্য আলাদাভাবে লিখে রাখুন।

## Build
- Android Studio-তে এই ফোল্ডারটি Open করুন।
- Gradle sync শেষ হতে দিন।
- JDK 17 ব্যবহার করুন।
- Build > Build Bundle(s) / APK(s) > Build APK(s) নির্বাচন করুন।
- APK সাধারণত `app/build/outputs/apk/debug/app-debug.apk`-এ তৈরি হবে।

## Android permissions
Android 12+ এ Bluetooth Connect permission চাওয়া হয়। প্রিন্টারটি আগে ফোনের Bluetooth settings-এ Pair করুন।

## প্রকল্পের প্যাকেজ
`com.gazistore.smartprint`
