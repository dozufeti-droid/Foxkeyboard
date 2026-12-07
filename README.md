# Fox Keyboard



**Fox Keyboard** is Sri Lanka's premier open-source Sinhala keyboard app for Android. Designed with privacy in mind to help users avoid government tracking, it promotes open-source collaboration and is entirely donation-based. This lightweight, fast-performing keyboard supports Android 6.0 and above, ensuring broad compatibility across devices.

Available on **[F-Droid](https://f-droid.org/)** for easy, secure installation without reliance on proprietary app stores.
---
<a href='#'><img alt='Get it on Google Play' src='https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png' height=80/></a> <a href="https://f-droid.org/en/packages/unicode.sinhala.com"><img src="https://fdroid.gitlab.io/artwork/badge/get-it-on-en.svg" alt="Get it on F-Droid" height=80/></a> <a href="https://f-droid.org/en/packages/unicode.sinhala.com"></a>

---

## Key Features

### Multi-Language Typing Support
- Sinhala typing using the **Wijesekara standard layout**.
- Singlish typing (transliteration from English to Sinhala for intuitive input).
- Full English typing mode.
- Integrated emoji keyboard for expressive communication.

### Themes and Customization
- Dark mode and light mode for comfortable use in any lighting.
- Customizable text size and keyboard height to suit your preferences.
- Modern, user-friendly UI for a seamless experience.

### Performance and Privacy
- Fast and lightweight design – minimal resource usage for smooth operation.
- Open-source codebase to foster community contributions and transparency.
- Local typing and suggestions, with optional network translation and voice typing.

---

## Installation

1. **Download from F-Droid**  
   Search for **"Fox Keyboard"** on F-Droid.

2. **Enable the keyboard**  
   `Settings > System > Languages & input > Virtual keyboard > Manage keyboards`

3. **Select Fox Keyboard** as your default input method.

**Manual Installation**  
Download the APK from the [releases page](https://github.com/dozufeti-droid/Foxkeyboard/releases) and sideload it.

---
---

## Input Method & Privacy Notice

Fox Keyboard is an Android input method (IME).  
Like all keyboard apps, it must process user input in order to function.

Privacy and data handling in this version:
- Ordinary keyboard typing and offline suggestions are processed locally. Optional personalized suggestions can store learned words on the device.
- Internet access is required for optional AI translation. When the user requests translation, the selected provider receives the text to translate and any authentication or request metadata required by that service. Provider privacy and retention policies apply.
- Voice typing uses the Android speech recognition service; audio and related data handling depend on the installed service and its settings.
- Optional clipboard history is stored locally in app-private preferences. Unpinned history expires after 12 hours (cleanup runs while the process is alive or when history is next loaded); pinned entries remain until removed or unpinned. Android's system clipboard is separate.
- API keys and new clipboard history writes use separate Android Keystore-backed AES-GCM encryption keys. Existing clipboard history is migrated on access; if encryption fails, its legacy value is retained rather than overwritten. History with a lost or unavailable key cannot be read until the key becomes available, or explicitly cleared by the user.
- Password and no-personalized-learning fields restrict translation, history access and personalization. Android backup and cleartext network traffic are disabled in the manifest.
---
## Usage

- Switch between layouts (Sinhala, Singlish, English, Emoji) via the **globe key** or **settings menu**.
- Customize themes and sizes in the app's **settings**.
- For developers: fork the repo and contribute via pull requests!

---

<div align="center">
<img alt="App image" src="https://raw.githubusercontent.com/xzunk/Foxkeyboard/refs/heads/main/media/image/1.jpeg" width="30%">
<img alt="App image" src="https://raw.githubusercontent.com/xzunk/Foxkeyboard/refs/heads/main/media/image/2.jpeg" width="30%">
<img alt="App image" src="https://raw.githubusercontent.com/xzunk/Foxkeyboard/refs/heads/main/media/image/3.jpeg" width="30%">
</div>



---
## Contributing

We welcome contributions! This project is open-source to encourage collaboration from the Sri Lankan developer community and beyond.  


---

## Donations

Fox Keyboard is free and donation-based. Support the project to help us maintain and improve it: see **Settings > Donate** in the app.

---

## License

This project is licensed under the **GNU General Public License v3.0**. See the [LICENSE](LICENSE) file for details.

---
[![GPLv3 License](https://img.shields.io/badge/License-GPL%20v3-yellow.svg)](https://opensource.org/licenses/)
---
## Contact

- **Issues:** Report bugs or suggest features on GitHub Issues.
- **Email:** fox@unicodesinhala.com

Thank you for using **Fox Keyboard** – empowering Sinhala typing with privacy and openness!
