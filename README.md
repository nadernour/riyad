# Riyad al-Salihin

![Riyad al-Salihin](docs/images/banner.png)

A free, offline Android app for reading Imam al-Nawawi's *Riyad al-Salihin* (رياض الصالحين), with the word meanings and benefits of *Nuzhat al-Muttaqin* (نزهة المتقين).

**[Get it on Google Play](https://play.google.com/store/apps/details?id=com.nad.riyadalsalheen)**

<p>
  <img src="docs/images/hadith.png" width="30%" alt="A hadith">
  <img src="docs/images/meanings.png" width="30%" alt="Word meanings and benefits">
  <img src="docs/images/search.png" width="30%" alt="Search">
</p>

## Features

- One hadith per page, with its word meanings, benefits and narrator's biography
- Chapter introductions, with the verses they quote
- Search by word, hadith number or chapter name
- Bookmarks, sharing, reading themes and text sizes
- Text checked against the printed book
- Works on phones and tablets, Android 7.0 and up

## Build

You need Java 17 or newer and the Android SDK, with `ANDROID_HOME` set to the SDK's folder.

```
git clone https://github.com/nadernour/riyad.git
cd riyad/android
./gradlew assembleDebug
```

On Windows, the last line is `gradlew.bat assembleDebug`. The app is then in `app/build/outputs/apk/debug/app-debug.apk`.

Or open the `android` folder in Android Studio and press Run.

## What's in the repository

- [android/](android/README.md): the app and its tests
- [book_data/](book_data/README.md): the book's text, and the tools that check it and build the app's database

## Credits and license

- **Book:** *Riyad al-Salihin* by Imam al-Nawawi, with *Nuzhat al-Muttaqin* by Dr. Mustafa Said al-Khin and co-authors (Mu'assasat al-Risala)
- **Text sources:** [aljam3.com](https://aljam3.com), [Tanzil](https://tanzil.net) (Qur'an), [sunnah.com](https://sunnah.com), [hadith-api](https://github.com/fawazahmed0/hadith-api)
- **Fonts:** Noto Naskh Arabic and Noto Sans Arabic (SIL Open Font License)

The code is under the [MIT License](LICENSE). The text of *Nuzhat al-Muttaqin* belongs to its authors and publisher.

Developed by [Nader Hegazy](https://nadernour.github.io/).
