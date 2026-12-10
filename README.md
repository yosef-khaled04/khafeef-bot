<p align="center">
  <img src="docs/logo.png" alt="Khafeef logo" width="160">
</p>

<h1 align="center">Khafeef Bot ⚡ خفيف</h1>

<p align="center">
  A Telegram bot that makes recorded lectures light enough to download on weak, expensive internet.<br>
  <span dir="rtl">بوت تيليجرام بيصغّر المحاضرات المسجلة عشان تنزل حتى على النت الضعيف.</span></p>

<p align="center">
  <a href="https://t.me/khafeef_bot">Try the bot</a> ·
  <a href="https://yosef-khaled04.github.io/khafeef/">Landing page</a>
</p>

---

## The problem

Students in North Gaza study from recorded lectures on weak, expensive internet. In my interviews, one student counted about **15 hours in one week** just waiting for downloads. One-hour videos stop, restart from zero, and pile up before exams.

## How it works

1. A lecturer or class representative sends the lecture video to the bot.
2. The bot shrinks it with **FFmpeg**: one picture per second at 720p, plus low-bitrate mono audio. Screens, code and slides stay readable.
3. The bot sends back the light version. They forward it to the class group, and every student downloads it quickly and studies offline.

## First results

| Video | Before | After | Saved |
|---|---|---|---|
| Promo video (0:39) | 3.4 MB | 0.3 MB | 92% |
| Coding walkthrough (7:24) | 17.7 MB | 2.2 MB | 87% |

Results from early tests on my own videos. Lectures with a lot of motion will look choppy; Khafeef is made for screen and slide lectures.

## Tech stack

- **Java 21** + **Maven**
- [TelegramBots](https://github.com/rubenlagus/TelegramBots) (long polling)
- **FFmpeg** for compression

## Run it locally

Requirements: Java 21, Maven, and FFmpeg on your `PATH`.

1. Create a bot with [@BotFather](https://t.me/BotFather) and copy its token.
2. Set the token as an environment variable (never put it in the code):

   ```powershell
   # Windows PowerShell
   $env:BOT_TOKEN = "your-token"
   ```
   ```bash
   # Linux / macOS
   export BOT_TOKEN="your-token"
   ```
3. Run:

   ```bash
   mvn clean compile exec:java
   ```

## Current limits

- The standard Telegram Bot API lets bots download files up to **20 MB**, so longer lectures need a self-hosted Bot API server (planned).
- The bot runs on my laptop for now, so it only answers while it is on.

## Roadmap

- [ ] Self-hosted Bot API server for files up to 2 GB
- [ ] Docker image and a small cloud server (always on)
- [ ] Short text summary and key points for each lecture (class plan)
- [ ] Pilot with real classes at UCAS

## About

Built by **Yousef Saleh** ([@yosef-khaled04](https://github.com/yosef-khaled04)), a student at the University College of Applied Sciences (UCAS), Gaza, as part of the *Advanced Entrepreneurship Skills* course (ITCS 4207).
