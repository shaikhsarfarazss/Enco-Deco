# Enco-Deco 🛡️

A privacy-focused, overlay-based text encoding and decoding Android application. Enco-Deco provides a seamless floating bubble interface to encode your outbound messages and decode incoming secret messages directly over your favorite chat applications (like WhatsApp), ensuring your conversations remain private and secure.

## 🚀 Features

* **Floating Bubble Interface:** A persistent, non-intrusive floating bubble that gives you one-tap access to encryption and decryption tools.
* **In-Place Decoding:** Double-tap the bubble to open a secure decode panel that overlays on top of the active chat. It automatically scrapes and decodes text without closing your soft keyboard.
* **Smart Metadata Filtering:** Intelligently ignores timestamps, dates, contact names, and editable typing bars to only decode the actual message content.
* **Accessibility Integration:** Utilizes Android's Accessibility Services to seamlessly read incoming messages and write encoded text back into your chat input fields.
* **Highly Customizable:** Adjustable font sizes (10sp to 40sp), dark/light mode support, and customizable idle timeouts.
* **System-Aware:** Automatically dismisses overlays when navigating to the home screen or recent apps.

## 🛠️ Tech Stack

Enco-Deco is built with modern Android development practices:

* **Language:** 100% Kotlin
* **UI Framework:** Jetpack Compose (Material 3)
* **Architecture:** MVVM (Model-View-ViewModel) with Clean Architecture principles
* **Dependency Injection:** Dagger Hilt
* **Concurrency:** Kotlin Coroutines & Flow
* **Overlay Management:** Android WindowManager with advanced layering (keeps keyboard interactive while showing the decode panel)

## 🏗️ Getting Started

### Prerequisites
* Android Studio (latest stable version)
* Android Device or Emulator running Android 8.0 (API level 26) or higher.

### Installation
1. Clone the repository:
   `bash
   git clone https://github.com/shaikhsarfarazss/Enco-Deco.git
   `
2. Open the project in Android Studio.
3. Build and run the app on your device.

### Permissions Required
Upon first launch, Enco-Deco will request two critical permissions:
1. **Display over other apps (System Alert Window):** Required to display the floating bubble and decode panel.
2. **Accessibility Service:** Required to read the text on your screen for decoding and to write encoded text into your chat inputs.

## 🛡️ Privacy & Security
Enco-Deco processes all encoding and decoding entirely **locally on your device**. No messages, metadata, or personal information are ever sent to external servers. The overlay uses the FLAG_SECURE window parameter to prevent screenshots of your decoded, sensitive messages.

## 🤝 Contributing
Contributions, issues, and feature requests are welcome! Feel free to check the [issues page](https://github.com/shaikhsarfarazss/Enco-Deco/issues).

## 📝 License
This project is licensed under the MIT License.
