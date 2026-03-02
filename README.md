# 📱 Menu Recognition App

An Android application that recognises restaurant menu orders from OCR text input and automatically parses them into structured grouped ingredients.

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
