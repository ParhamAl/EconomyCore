<div align="center">

# ⚡ EconomyCore

**پلاگین همه‌کاره (All-in-One) EconomySMP — کاملاً متن‌باز، بدون DRM و با پشتیبانی همگانی**  
سازگار با **CraftBukkit، Bukkit، Spigot، Paper، Purpur، Pufferfish، Folia و Canvas** — نسخه‌های **1.16.5 تا 1.21.11+ / 26.x** (جاوا 17+)

<p>
  <img src="https://img.shields.io/badge/Version-v1.0.0-00b894?style=for-the-badge" alt="Version v1.0.0" />
  <img src="https://img.shields.io/badge/Minecraft-1.16.5%20--%201.21.11%2B%20%2F%2026.x-5865F2?style=for-the-badge" alt="Minecraft Versions" />
  <img src="https://img.shields.io/badge/Platforms-Paper%20%E2%80%A2%20Folia%20%E2%80%A2%20Spigot%20%E2%80%A2%20Bukkit-f39c12?style=for-the-badge" alt="Platforms" />
</p>
<p>
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+" />
  <img src="https://img.shields.io/badge/Storage-MariaDB%20%E2%80%A2%20MySQL%20%E2%80%A2%20SQLite%20%E2%80%A2%20MongoDB-003545?style=for-the-badge" alt="Storage" />
  <img src="https://img.shields.io/badge/Tests-30%2F30%20Passing-2ecc71?style=for-the-badge" alt="Tests Passing" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
</p>

[🇬🇧 English](README.md) · 🇮🇷 **فارسی** · [⬇️ دانلود آخرین نسخه (JAR)](https://github.com/craftlolo18-ctrl/EconomyCore/releases/latest)

</div>

---

<div dir="rtl">

## معرفی کلی پروژه

پلاگین **EconomyCore** یک هسته کامل و حرفه‌ای برای سرورهای **EconomySMP / DonutSMP** است که تمامی منوها، ظاهر GUIها (مدل ۲۷ اسلاته تمیز و بدون شیشه‌های مزاحم)، رنگ‌بندی‌های Hex، اسکوربورد انیمیشنی، تب‌لیست رتبه‌بندی‌شده، افکت‌های صوتی استاندارد و سیستم‌های اقتصادی و PvP را با دقت بسیار بالا بازتولید کرده و در عین حال **تمام محدودیت‌ها و نواقص نسخه‌های تجاری بسته** را برطرف می‌کند.

- **کاملاً بدون DRM و بدون وابستگی به لودر خارجی** — هیچ کلید لایسنس یا پلاگین اضافی نیاز ندارد.
- **پشتیبانی همگانی از نرم‌افزارها و نسخه‌ها** — اجرای بومی روی **CraftBukkit، Bukkit، Spigot، Paper، Purpur، Pufferfish، Folia و Canvas** از نسخه **1.16.5 تا 1.21.11+ / 26.x** (بدون وابستگی مستقیم به `net.md_5.bungee`).
- **پشتیبانی کامل از دیتابیس‌ها** — **MariaDB** (درایور بومی + بهینه‌سازی HikariCP)، **MySQL**، **SQLite** (با حالت **WAL**) و **MongoDB**.
- **سازگاری کامل با Folia** — استفاده از `TaskScheduler` اختصاصی برای تفکیک تسک‌های Global، Region، Entity و Async.
- **پشتیبانی از ۸ زبان زنده دنیا** — انتخاب زبان اختصاصی برای هر بازیکن با دستور `/language` شامل: **انگلیسی (`en`)، فارسی (`fa`)، روسی (`ru`)، چینی (`zh`)، اسپانیایی (`es`)، آلمانی (`de`)، ترکی (`tr`) و عربی (`ar`)**.
- **اقتصاد کاملاً متعادل و ضدآربیتراژ** — تمامی آیتم‌های پولی `/shop` به صورت ریاضی طوری قیمت‌گذاری شده‌اند که حتی با حداکثر ضریب فروش (`4.8x = 3.0x × 1.6x`) امکان سوءاستفاده خرید/فروش وجود نداشته باشد.
- **تست‌شده و آماده بهره‌برداری** — **۳۰/۳۰ تست خودکار JUnit 5 موفق** (شامل تست واقعی CRUD پایگاه داده SQLite با HikariCP، اعتبارسنجی هر ۲۱ فایل YAML، چیدمان دقیق `/shop`، تست ضدآربیتراژ و تست استرس/امنیت همزمان) به همراه **اسموک‌تست زنده روی سرور Paper 1.20.4**.

---

## برتری‌ها نسبت به نسخه اصلی EconomySMP Core

| قابلیت | نسخه استاندارد | EconomyCore v1.0.0 |
|---|---|---|
| قفل و لایسنس (DRM) | نیازمند لودر و کلید | **کاملاً باز و بدون DRM** |
| پشتیبانی از Folia | ناقص / محدود | **اسکجولر کامل و بومی Folia** |
| چندزبانه‌بودن | تک‌زبانه | **۸ زبان داخلی + منوی `/language`** |
| حراجی (`/ah`) | نیازمند پلاگین جدا | **داخلی و کامل** (دسته‌بندی، جستجو، مالیات، محدودیت، Claim Box) |
| سفارش خرید (`/orders`) | نیازمند پلاگین جدا | **داخلی و کامل** (Escrow، تحویل جزئی، بخش My Orders، بازگشت وجه) |
| آپدیت کانفیگ‌ها | ادغام دستی | **مهاجرت خودکار (Auto-Migration) فایل‌های YAML** |
| جستجوی تیم (`/team`) | ناقص / در حال توسعه | **جستجوی واقعی از طریق چت** |
| جوایز Billford | فقط آیتم | **پشتیبانی از آیتم و اجرای کامند کنسول** |
| همگام‌سازی بین سروری | نیازمند افزونه پولی | **Redis Pub/Sub داخلی و اختیاری** |
| مدیریت کامندها و Aliasها | ثابت | **قابل تنظیم و خاموش/روشن در `config.yml`** |
| نمایش قیمت روی آیتم | ساده | **نمایش زنده با PacketEvents + تایمر ابزارهای Amethyst** |
| اندرچست | ۳ ردیف پیش‌فرض | **۶ ردیف (۵۴ اسلات) دائمی + مشاهده آنلاین و آفلاین** |

---

## معماری و ساختار کد (۶۸ کلاس جاوا)

<div dir="ltr">

```text
src/main/java/com/economycore/
├── EconomyCorePlugin.java          # هسته اصلی راه‌اندازی، اتصال ماژول‌ها و کامندها
├── command/                        # ثبت پویا، Aliasها و Tab-Complete
│   └── CommandRegistry.java
├── compat/                         # لایه سازگاری بین‌نسخه‌ای و Folia
│   ├── ColorUtil.java              # رنگ‌های Hex، گرادیانت، MiniMessage و Small-Caps
│   ├── CompatUtil.java             # Resolver امن متریال، انچنت، پارتیکل و شالکر
│   ├── NumberFormatUtil.java       # فرمت‌سازی اعداد، زمان، k/m/b و نوار پیشرفت
│   └── TaskScheduler.java          # اسکجولر یکپارچه Spigot/Paper/Folia
├── config/                         # مدیریت کانفیگ، زبان و صداها
│   ├── ConfigManager.java          # ۱۳ فایل YAML با مهاجرت خودکار
│   ├── LanguageManager.java        # موتور بومی‌سازی ۸ زبانه
│   └── SoundManager.java           # پخش صداهای Namespaced بدون enum ثابت
├── storage/                        # لایه ذخیره‌سازی و همگام‌سازی
│   ├── StorageProvider.java
│   ├── SqlStorageProvider.java     # HikariCP + SQLite / MySQL / MariaDB
│   ├── MongoStorageProvider.java   # پشتیبانی از MongoDB
│   ├── ItemSerializer.java         # تبدیل Base64 برای آیتم‌ها و اندرچست ۶ ردیفه
│   ├── RedisSyncService.java       # ارتباط بین سروری Pub/Sub
│   └── RedisJedisBackend.java
├── model/                          # ۱۱ مدل داده‌ای (Profile, Team, Bounty, Order, Cuboid و...)
├── manager/                        # ۲۲ منیجر تخصصی (Economy, Worth, Sell, Shop, AH, Orders و...)
├── gui/                            # ۸ کلاس GUI مبتنی بر InventoryHolder (امن و ضدکلیک‌باگ)
├── listener/                       # ۶ لیسنر رویدادها (PvP، Amethyst، ShopChest، World، Chat)
└── hook/                           # ۶ اتصال نرم (Vault، PlaceholderAPI، LuckPerms، PacketEvents، Lunar)
```

</div>

---

## چیدمان دقیق `/shop` (مطابق ویدیو و ساختار اصلی)

منوی `/shop` دقیقاً با **ساختار ۲۷ اسلاته تمیز و بدون شیشه مشکی اضافی** طراحی شده است:

- **منوی اصلی (`27` اسلات):** ۵ دسته‌بندی متمرکز در ردیف دوم (`11` تا `15`):
  - اسلات `11` — **End** (`END_STONE`)
  - اسلات `12` — **Nether** (`NETHERRACK`)
  - اسلات `13` — **Gear** (`TOTEM_OF_UNDYING`)
  - اسلات `14` — **Food** (`COOKED_BEEF`)
  - اسلات `15` — **Shard Shop** (`AMETHYST_SHARD`)
  - اسلات `16` — **Blocks** (به صورت پیش‌فرض غیرفعال `ENABLED: false` و قابل فعال‌سازی از `shop.yml`)
- **منوی هر دسته‌بندی (`27` اسلات):** ۹ آیتم منظم در ردیف دوم (اسلات‌های `9` تا `17`)، دکمه بازگشت در اسلات `18` و دکمه‌های صفحه قبل/بعد در اسلات‌های `19` و `26` (در صورت چندصفحه‌ای بودن).
- **Shard Shop (۲ صفحه):**
  - **صفحه ۱ (`9` تا `17`):** ۹ اسپانر شامل `PIG`، `COW`، `ZOMBIE`، `SPIDER`، `SKELETON`، `CREEPER`، `ZOMBIFIED_PIGLIN`، `BLAZE` و `IRON_GOLEM`.
  - **صفحه ۲ (`10` تا `15`):** ۶ ابزار Amethyst (`DRILL`، `AXE`، `SELLAXE`، `SHOVEL`، `BUCKET`، `BOOSTER`) با تایمر زنده ۲۴ ساعته.
- **منوی تأیید خرید (`27` اسلات):** ظاهر تمیز بدون شیشه اضافی، دکمه‌های کم‌کردن (`9–11`)، پیش‌نمایش (`13`)، اضافه‌کردن (`15–17`)، لغو (`21`) و تأیید (`23`) همراه با افکت صوتی روی تمام دکمه‌ها.

---

## امکانات اصلی پلاگین

- **اقتصاد و بانکداری:** `/balance`، `/pay` (پشتیبانی از آفلاین)، `/baltop`، `/eco` و تاریخچه کامل تراکنش‌ها (`/transactions`).
- **شروع امن:** هیچ پول یا شارد پیش‌فرض رایگان به بازیکن داده نمی‌شود (`STARTING-BALANCE: 0.0` و `STARTING-SHARDS: 0`).
- **فروش و قیمت‌گذاری پویا:** `/sell` (با پشتیبانی از شالکر)، `/sellmulti` (۹ دسته × ۲۰ سطح)، `/sellhistory` و `/worth [hand]`.
- **حراجی و سفارش خرید:** سیستم کامل `/ah` و `/orders` همراه با بخش **My Orders** برای پیگیری پیشرفت سفارش‌ها.
- **چست‌شاپ فیزیکی:** ساخت و مدیریت چست‌های فروش توسط ادمین (`/shopchest`) با پشتیبانی کامل از تقسیم استک‌ها.
- **ابزارهای Amethyst:** دریل ۳×۳، تبر درخت‌زن، تبر فروش، بیل ۳×۳، سطل آب‌خشک‌کن و بوستر ۴ برابری شارد با **تایمر زنده بدون لرزش آیتم در دست**.
- **تیم و هوم‌ها:** `/team` (با جستجوی واقعی، دسترسی‌ها، PvP و دکمه هوشمند SetHome/Home)، `/home` با امکان تغییر نام و پنل ادمینی `/homes`.
- **ناوبری و مناطق:** `/rtp`، `/portal`، `/setrtpzone`، `/setnohome`، `/warp`، `/spawn`، `/afk`، چوب انتخاب (`/economycore wand`) و انتقال خودکار به AFK.
- **مبارزه و PvP:** تنظیم ضریب دمیج End Crystal و Respawn Anchor، ضد Stasis Chamber، تگ کامبت، `/bounty` و تاریخچه کیل/دث (`/killhistory`).
- **ابزارهای کاربردی:** اندرچست ۶ ردیفه دائمی (`/enderchestsee`)، NPC چرخشی Billford، `/keyall`، `/store`، `/nightvision` و `/phantom` با LuckPerms، ClearLag و اسکوربورد انیمیشنی بدون اعداد قرمز کناری.

---

## دستورات کلیدی پلاگین

| دستور | نام مستعار | پرمیشن | توضیح |
|---|---|---|---|
| `/balance [player]` | `bal`, `money` | — | مشاهده موجودی پول |
| `/pay <player> <amount>` | — | — | انتقال پول (پشتیبانی آفلاین) |
| `/baltop` | `balancetop` | — | رده‌بندی ثروتمندترین‌ها |
| `/shards [player]` | — | — | مشاهده تعداد شارد |
| `/sell` | — | — | منوی فروش آیتم‌ها و شالکرها |
| `/sellmulti` | `multi` | — | مشاهده ضریب فروش ۹ دسته |
| `/sellhistory` | — | — | تاریخچه فروش بازیکن |
| `/worth [hand]` | `price`, `prices` | — | مشاهده قیمت آیتم‌ها |
| `/shop` | — | — | فروشگاه اصلی و Shard Shop |
| `/store` | — | — | نمایش لینک فروشگاه سرور |
| `/ah` | `auction` | — | حراجی بازیکنان |
| `/orders` | `order`, `buyorders` | — | سفارش‌های خرید و My Orders |
| `/bounty [player] [amount]` | — | — | گذاشتن یا مشاهده جایزه سر |
| `/team` | `teams`, `clan` | — | مدیریت تیم‌ها |
| `/home` / `/sethome` / `/delhome` | — | — | مدیریت هوم‌ها و تغییر نام |
| `/rtp` / `/spawn` / `/afk` / `/warp` | — | — | تلپورت و ناوبری |
| `/billford` | — | — | تریدر چرخشی Billford |
| `/language` | `lang` | — | تغییر زبان بازیکن (۸ زبان) |
| `/nightvision` / `/phantom` | `nv` | LuckPerms | قابلیت‌های مخصوص رنک‌ها |
| `/enderchestsee <player>` | `ecsee` | `economycore.admin` | مشاهده اندرچست ۶ ردیفه |
| `/shopchest <create\|delete\|list>` | — | `economycore.admin` | مدیریت چست‌شاپ‌ها |
| `/portal` / `/setrtpzone` / `/setnohome` | — | `economycore.admin` | مدیریت پورتال و مناطق مکعبی |
| `/economycore <subcommand>` | `ec` | `economycore.admin` | `reload`, `wand`, `amethyst`, `givespawner`, `setworth`, `nextbillford`, `keyall`, `clearlag`, `wipe`, `transactions`, `kds`, `crystalDamage`, `anchorDamage`, `saveProfiles`, `saveTeams`, `setSpawnLocation`, `setAfkLocation`, `spawnnpc billford` |

---

## پلیس‌هولدرهای PlaceholderAPI

- `%economy_nicestMoney%` / `%economy_money%` / `%economy_money_short%`
- `%economy_shards%` / `%economy_shards_formatted%`
- `%economy_kills%` / `%economy_deaths%` / `%economy_kd%` / `%economy_killstreak%` / `%economy_highest_killstreak%`
- `%economy_playtime%` / `%economy_blocks_placed%` / `%economy_blocks_broken%` / `%economy_mobs_killed%`
- `%economy_team%` / `%economy_team_members%`
- `%economy_bounty%` / `%economy_bounty_raw%`
- `%economy_in_combat%` / `%economy_chat_color%`
- `%economy_lb_<stat>_<pos>_name%` و `%economy_lb_<stat>_<pos>_value%`

---

## راهنمای بیلد و نصب

### پیش‌نیازها
- **Java 17+**
- **Maven 3.9+** (فقط برای بیلد از سورس)
- **افزونه‌های پیشنهادی:** `Vault`، `LuckPerms`، `PlaceholderAPI`، `PacketEvents`، `ViaVersion`

### بیلد و اجرای تست‌ها

<div dir="ltr">

```bash
mvn clean test package
```

</div>
خروجی نهایی در مسیر `target/EconomyCore-1.0.0.jar` تولید می‌شود.  
وضعیت آخرین نسخه نهایی (Release Audit):
- **۶۸ فایل جاوا** بدون وابستگی مستقیم به `InventoryView.getTopInventory()` / `org.bukkit.Sound` / `net.md_5.bungee`
- **ضد-دوپ کامل** در `/sell`، تبر فروش Amethyst، Billford، Auction House، Buy Orders و پرداخت‌های اتمی
- **ایمنی کامل ترد در Folia** در `ShardAfkManager`, `ClearLagManager`, `TeleportManager`, `EnderChestManager`, `ScoreboardTabManager`
- **تست‌های خودکار `30/30` JUnit 5 موفق (`0 Failures, 0 Errors`)** + **تست زنده ۱۰۰ بازیکن فیک با TPS ثابت 20.0 و صفر خطا**

### نصب روی سرور
1. فایل `EconomyCore-1.0.0.jar` را داخل پوشه `plugins/` قرار دهید.
2. سرور را یک بار اجرا کنید تا تمام ۲۱ فایل کانفیگ و زبان ساخته شوند.
3. فایل‌های `database.yml`، `config.yml`، `shop.yml`، `worth.yml` و `scoreboard.yml` را بر اساس نیاز تنظیم کنید.
4. با دستور `/economycore reload` تغییرات را اعمال کنید.

</div>

---

<div align="center">

ساخته‌شده با ❤️ توسط **Parham Al** · منتشرشده تحت [لایسنس MIT](LICENSE)

</div>
