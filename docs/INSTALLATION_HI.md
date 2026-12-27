# NEXORA INVENTORY PRO — इंस्टॉलेशन गाइड (हिंदी)

## 1. आवश्यक टूल

- Android Studio का हाल का stable संस्करण और Android SDK 35
- JDK 17 (Android Studio का bundled JDK उपयोग किया जा सकता है)
- Node.js 20 या नया संस्करण
- Supabase प्रोजेक्ट

## 2. Supabase डेटाबेस तैयार करें

1. Supabase में नया प्रोजेक्ट बनाएँ।
2. SQL Editor खोलें और `supabase/migrations/001_core.sql` की सामग्री चलाएँ।
3. Authentication में Email provider चालू करें।
4. किसी उपयोगकर्ता को अभी organization से जोड़ने के लिए `organizations` बनाएँ और `organization_members` में उस Auth user UUID के साथ membership डालें। उत्पादन में इस काम के लिए सुरक्षित onboarding RPC/API जोड़ें; सार्वजनिक client को membership role बदलने की अनुमति न दें।
5. Project URL और public anon key backend की `.env` फ़ाइल में रखें। `service_role` key को Android या Git repository में कभी न डालें।

## 3. Backend चलाएँ

```bash
cd backend
cp .env.example .env
# .env में SUPABASE_URL, SUPABASE_ANON_KEY और PORT सेट करें
npm install
npm run dev
```

सफल होने पर API `http://localhost:3000` पर सुनती है। Emulator से API तक पहुँचने के लिए Android में `10.0.2.2` host इस्तेमाल होता है। वास्तविक फोन पर कंप्यूटर का LAN IP डालें। सार्वजनिक server पर HTTPS अनिवार्य रखें।

## 4. Android Studio में ऐप चलाएँ

1. Android Studio में `android/` folder खोलें।
2. Gradle sync पूरा होने दें और Android SDK 35 इंस्टॉल करें।
3. Android Studio में Run दबाकर emulator या फोन चुनें।
4. डिफ़ॉल्ट API URL emulator के लिए `http://10.0.2.2:3000/` है। इसे बदलने के लिए `android/gradle.properties` में `NEXORA_API_BASE_URL=https://your-api.example/` सेट करें।
5. इस प्रारंभिक चरण में product/stock का स्थानीय Room flow काम करता है। वास्तविक API sync के लिए Auth token acquisition/refresh को ऐप में जोड़ना अभी बाकी है।

## 5. Debug APK बनाना

Android Studio Terminal में:

```bash
cd android
./gradlew assembleDebug
```

Windows पर:

```bat
gradlew.bat assembleDebug
```

APK यहाँ मिलेगा: `android/app/build/outputs/apk/debug/app-debug.apk`। इसे केवल परीक्षण के लिए रखें; यह signed production release नहीं है।

## 6. Signed APK / AAB

1. Android Studio में **Build > Generate Signed Bundle / APK** चुनें।
2. नया keystore बनाएँ या सुरक्षित release keystore चुनें।
3. keystore password और signing credentials को password manager/CI secrets में रखें; repository, source code या APK के साथ commit/share न करें।
4. Play Store के लिए Android App Bundle (AAB) चुनें। निजी वितरण में signed APK चुना जा सकता है।
5. Release से पहले HTTPS API, production Supabase policies, permissions, privacy policy और workflows की जाँच करें।

## 7. GitHub Actions

`.github/workflows/android-apk.yml` push या manual dispatch पर debug APK build करता है और artifact अपलोड करता है। Release signing को जोड़ते समय keystore और passwords केवल GitHub Actions Secrets में रखें।

## 8. ज़रूरी सावधानी

यह Phase 1 foundation है, पूर्ण ERP नहीं। Authentication UI, role administration, cloud/offline conflict resolution, billing, GST edge cases, barcode scanner, printer और reports को आगे के चरणों में implement/test करना होगा। असली व्यापार डेटा डालने से पहले security review और backup परीक्षण कराएँ।
