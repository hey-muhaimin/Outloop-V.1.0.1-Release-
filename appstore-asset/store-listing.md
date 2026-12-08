# Outloop — App Store & Google Play Listing Assets

Complete store metadata, copy, policy disclosures, and asset inventory for **Outloop** (`com.suprbuild.outloop.beta`).

---

## 1. Store Listing Copy (Google Play Policy Compliant)

### App Title (26 / 30 characters)
```
Outloop: Pause Short Feeds
```

### Subtitle / Short Description (76 / 80 characters)
```
Gently pause Shorts, Reels, and Watch feeds on-device without deleting apps.
```

### Promotional Text (166 characters)
```
Keep the apps you rely on for friends, creators, and messages—while Outloop gently steps in when an endless short-form video loop opens.
```

### Full Description
```
Keep your apps. Reclaim your attention.

You open an app to reply to a message or look up a tutorial—and twenty minutes later, you are still scrolling through short-form videos you never came for.

Outloop helps you stay connected to the apps you need without getting pulled into endless video loops. Whenever a Shorts, Reels, or Watch feed opens in an app you select, Outloop gently steps in right on your device.

CHOOSE HOW OUTLOOP STEPS IN
• Gentle reminder (Recommended): Displays a calm pause screen asking if you want to return to your intention, allow once, or snooze for 15 minutes.
• Take me back: Automatically returns you to the previous screen.
• Go to the home tab: Navigates back to the app's main screen instead of the short-form feed.

DESIGNED FOR REAL LIFE
• Per-app rules: Customize behavior and cooldown intervals individually for YouTube, Instagram, Facebook, Snapchat, Reddit, or custom apps.
• Quick breaks from Home: Step back for 5 minutes, 15 minutes, or 1 hour whenever you want uninterrupted browsing.
• Quiet hours: Schedule automatic off-hours so protection steps back on your terms.
• Calm Insights: View daily, 7-day, and 30-day feed pause summaries and estimated time reclaimed—computed strictly from confirmed exits.
• Light & Dark modes: Warm botanical surfaces crafted for comfortable reading day or night.

100% ON-DEVICE PRIVACY
• Zero cloud tracking: All feed detection, pause rules, and activity counts stay on your phone.
• Never reads personal content: Outloop only inspects technical screen labels in the apps you choose to detect when a Shorts, Reels, or Watch feed opens. Your messages, passwords, and watched videos are never read, stored, or transmitted anywhere.
• Optional local backup: Export or restore your rules and history as a local JSON file anytime.

ACCESSIBILITY SERVICE DISCLOSURE
Outloop uses Android's AccessibilityService API strictly to recognize when a supported short-form video feed opens inside the apps you explicitly enable, and to perform your chosen navigation or pause action. You can inspect everything Outloop sees in the in-app Privacy screen and turn the service off at any time in Android Settings.
```

### Release Notes (`v1.0.1`)
```
• Refined Outloop Liquid Light & Dark design across Home, Insights, Onboarding, and Per-App Rules
• Added interactive floating callout tooltips on the 7-day and 30-day Insights bar charts
• Updated pause overlay with breathing progress ring and quick Snooze / Allow Once controls
• Improved per-app cooldown controls (15s, 30s, 60s) and local JSON backup/restore
```

---

## 2. Store Classification & Data Safety

- **Primary Category**: Productivity (Secondary: Health & Fitness / Digital Wellbeing)
- **Content Rating**: Everyone / 4+
- **Privacy Policy URL**: `https://suprbuild.com/privacy`
- **Data Safety Summary**:
  - Data collected: **None**
  - Data shared with third parties: **None**
  - Processing location: **100% on-device** (Room + DataStore)
  - Permissions justification: `AccessibilityService` (core short-form feed detection & navigation action), `POST_NOTIFICATIONS` (optional pause/resume quick-action notification & daily digest).

---

## 3. Asset Directory Structure

| Folder | Asset Type | Dimensions | Count |
|---|---|---|---|
| `icons/` | Google Play Hi-Res Icon (Light & Dark), App Store 1024×1024 Icons, Adaptive Icon Layers (432×432), Icon Variants Showcase | 512×512, 1024×1024, 432×432, 1200×800 | 7 |
| `banners/` | Google Play Feature Graphic, Legacy Promo Graphic, Android TV / 16:9 Banner, Full HD Hero Banner, Social OpenGraph Card | 1024×500, 180×120, 1280×720, 1920×1080, 1200×630 | 5 |
| `screenshots-phone/` | Framed Phone Marketing Screenshots (Google Play 9:16) | 1080×1920 | 6 |
| `screenshots-phone-tall/` | Framed 6.7-inch High-DPI Phone Screenshots | 1290×2796 | 6 |
| `screenshots-tablet-7in/` | 7-inch Tablet Marketing Screenshots (Landscape & Portrait) | 1920×1200, 1200×1920 | 4 |
| `screenshots-tablet-10in/` | 10-inch Tablet Marketing Screenshots (Landscape & Portrait) | 2560×1600, 1600×2560 | 4 |
| `screenshots-raw/` | Unframed Clean App UI Captures (Light & Dark) | 780×1688 | 11 |
