# 📱 Menu Recognition App

[![Download APK](https://img.shields.io/badge/Download-APK-brightgreen?style=for-the-badge)](https://github.com/May-rain1989/Menu-Recognition/releases/latest)

An Android app that uses OCR to recognize menu text and convert it into structured ingredient output.

---

## 🚀 Features

- 📷 Capture menu text via camera (OCR ready)
- 🧠 Intelligent order parsing logic
- 🎨 Clean UI with grouped ingredient bubbles
- ➕ Add multiple menus and aggregate results
- 🧹 Clear/reset order summary
- ⚠️ Handles unknown menu detection gracefully

---

## 🛠 Tech Stack

- **Language:** Kotlin
- **Platform:** Android
- **UI:** XML Layouts
- **Architecture:** Activity-based
- **Build Tool:** Gradle (KTS)

---

## 📂 Project Structure
```
app/
├── MainActivity.kt
├── MenuParser.kt
├── UiGrouping.kt
├── GroupLineAdapter.kt
└── res/
```


---

## 🧠 Core Logic

The core logic is implemented in:

- `MenuParser.kt` – Parses OCR text into structured orders
- `UiGrouping.kt` – Handles ingredient grouping logic
- `GroupLineAdapter.kt` – Displays grouped items in styled UI bubbles

The app supports grouped ingredient bindings such as:

- Wagyu slice + Enoki mushrooms
- King salmon / Tooth fish / Green Lip Abalone
- Lobster + Fennel + Lime
- Fried Rice + Diced prawns / Beef mince

---

## 📸 Screenshots



---

## 📦 How to Run

1. Clone the repository
2. Open in Android Studio
3. Sync Gradle
4. Run on emulator or device

---

## 🎯 Future Improvements

- Improve OCR accuracy
- Add local database storage
- Add cloud sync support
- Improve UI animations

---

## 👤 Author

Richard Zhang
GitHub: https://github.com/May-rain1989

---

## Latest Update (v1.0)

### New Features
- OCR menu recognition from menu photos
- Automatic parsing of menu items and selections
- Ingredient expansion based on menu structure
- Grouped ingredient display in UI
- Support for adding multiple menu orders
- Automatic aggregation of ingredients across multiple orders
- Option to remove individual orders from the list

### UI Improvements
- Ingredient bubble display
- Better visual grouping

### Fixes
- Improved menu text normalization
- Better handling of missing selections