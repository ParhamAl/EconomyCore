<div align="center">

<img src="assets/banner.jpg" alt="EconomyCore Banner" width="100%" />

# ⚡ EconomyCore

**پلاگین همه‌کاره (All-in-One) EconomySMP — کاملاً متن‌باز، بدون DRM و با پشتیبانی همگانی**  
سازگار با **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Pufferfish · Folia · Canvas** — نسخه‌های **1.16.5 تا 1.21.11+ / 26.x** (جاوا 17+)

<p>
  <a href="https://github.com/ParhamAl/EconomyCore/actions/workflows/ci.yml">
    <img src="https://github.com/ParhamAl/EconomyCore/actions/workflows/ci.yml/badge.svg" alt="CI Build & Test" />
  </a>
  <a href="https://github.com/ParhamAl/EconomyCore/releases/latest">
    <img src="https://img.shields.io/github/v/release/ParhamAl/EconomyCore?style=for-the-badge&color=00b894&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/ParhamAl/EconomyCore/releases">
    <img src="https://img.shields.io/github/downloads/ParhamAl/EconomyCore/total?style=for-the-badge&color=0984e3&label=Downloads" alt="Total Downloads" />
  </a>
  <img src="https://img.shields.io/badge/Style-DonutSMP%20Ready-9b59b6?style=for-the-badge" alt="DonutSMP Style" />
  <img src="https://img.shields.io/badge/Tests-30%2F30%20Passing-2ecc71?style=for-the-badge" alt="Tests 30/30 Passing" />
</p>
<p>
  <img src="https://img.shields.io/badge/Minecraft-1.16.5%20--%201.21.11%2B%20%2F%2026.x-5865F2?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft Versions" />
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+" />
  <img src="https://img.shields.io/badge/Storage-MariaDB%20%E2%80%A2%20MySQL%20%E2%80%A2%20SQLite%20%E2%80%A2%20MongoDB-003545?style=for-the-badge" alt="Storage Backends" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
  </a>
</p>

[🇬🇧 English](README.md) · 🇮🇷 **فارسی** · [⬇️ دانلود v1.0.0](https://github.com/ParhamAl/EconomyCore/releases/latest) · [🐛 گزارش باگ](https://github.com/ParhamAl/EconomyCore/issues/new?template=bug_report.md) · [✨ پیشنهاد قابلیت](https://github.com/ParhamAl/EconomyCore/issues/new?template=feature_request.md)

</div>

---

<div dir="rtl">

## 📸 پیش‌نمایش منوها و GUIهای پلاگین

</div>

<div align="center">

<table>
  <tr>
    <td align="center" width="50%">
      <img src="assets/gui_shop.jpg" alt="EconomyCore /shop Main Menu" width="100%" /><br />
      <sub><b><code>/shop</code> منوی اصلی</b> — چیدمان تمیز ۲۷ اسلاته سبک DonutSMP</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/gui_shard_shop.jpg" alt="EconomyCore Shard Shop & Amethyst Tools" width="100%" /><br />
      <sub><b>Shard Shop</b> — ابزارهای ۲۴ ساعته Amethyst و اسپانرها</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/gui_confirm.jpg" alt="EconomyCore Stay-Open Confirm Purchase" width="100%" /><br />
      <sub><b>Confirm Purchase</b> — خرید پشت‌سرهم توتم بدون بسته شدن منو</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/gui_market.jpg" alt="EconomyCore Built-in Auction House" width="100%" /><br />
      <sub><b><code>/ah</code> حراجی</b> — جستجو، مرتب‌سازی و Claim Box داخلی</sub>
    </td>
  </tr>
</table>

</div>

---

<div dir="rtl">

## ✨ چرا EconomyCore؟

پلاگین **EconomyCore** یک هسته همه‌کاره و کاملاً حرفه‌ای در قالب یک فایل JAR برای سرورهای **EconomySMP / DonutSMP** است. تمامی منوها و GUIهای تمیز ۲۷ اسلاته، رنگ‌بندی Hex، اسکوربورد انیمیشنی، تب‌لیست رتبه‌بندی‌شده، افکت‌های صوتی Namespaced، قیمت‌گذاری پویا و ابزارهای PvP را به دقیق‌ترین شکل ارائه می‌دهد و در عین حال **کاملاً متن‌باز، بدون DRM و بدون بک‌دور** است.

- **۱۰۰٪ متن‌باز و بدون DRM** — بدون سرور لایسنس، بدون کلید دیسکورد و بدون نیاز به لودر خارجی.
- **پشتیبانی همگانی از نرم‌افزارها و نسخه‌ها** — اجرای بومی روی **CraftBukkit، Bukkit، Spigot، Paper، Purpur، Pufferfish، Folia و Canvas** از **1.16.5 تا 1.21.11+ / 26.x** بدون نیاز به ViaVersion یا وابستگی مستقیم به `net.md_5.bungee`.
- **سازگاری کامل با Folia** — استفاده از `TaskScheduler` اختصاصی برای تفکیک دقیق تسک‌های Global، Region، Entity و Async.
- **دیتابیس‌های حرفه‌ای** — پشتیبانی بومی از **MariaDB** (لود خودکار درایور + HikariCP)، **MySQL**، **SQLite (حالت WAL)** و **MongoDB** به همراه همگام‌سازی اختیاری **Redis Pub/Sub**.
- **ضد-دوپ و اقتصاد اتمی** — مقاوم در برابر باگ‌های دوپ در `/sell`، تبر فروش Amethyst، Billford، حراجی `/ah`، سفارش خرید `/orders` و انتقال‌های اتمی پول.
- **پشتیبانی از ۸ زبان زنده دنیا** — منوی `/language` اختصاصی برای هر بازیکن: **انگلیسی (`en`)، فارسی (`fa`)، روسی (`ru`)، چینی (`zh`)، اسپانیایی (`es`)، آلمانی (`de`)، ترکی (`tr`) و عربی (`ar`)**.
- **اقتصاد متعادل و ضدآربیتراژ** — تمامی آیتم‌های پولی `/shop` به صورت ریاضی بالاتر از سقف ضریب فروش (`4.8x = 3.0x × 1.6x`) قیمت‌گذاری شده‌اند.
- **تست‌شده و آماده پروداکشن** — **۳۰/۳۰ تست خودکار JUnit 5 موفق** + **تست استرس زنده ۱۰۰ بازیکن فیک روی Paper 1.20.4** با **TPS ثابت 20.0** و **صفر خطا**.

---

## 📊 مقایسه با نسخه‌های تجاری بسته

| قابلیت | نسخه‌های تجاری استاندارد | EconomyCore v1.0.0 |
| :--- | :--- | :--- |
| **لایسنس و قفل (DRM)** | نیازمند لودر و کلید | **۱۰۰٪ متن‌باز (MIT) و بدون DRM** |
| **پشتیبانی از Folia** | ناقص / محدود | **اسکجولر کامل و بومی Global / Region / Entity / Async** |
| **چندزبانه‌بودن** | تک‌زبانه | **۸ زبان داخلی + منوی `/language`** |
| **حراجی (`/ah`)** | نیازمند پلاگین جدا | **داخلی و کامل** (دسته‌بندی، جستجو، مالیات، Claim Box) |
| **سفارش خرید (`/orders`)** | نیازمند پلاگین جدا | **داخلی و کامل** (Escrow، تحویل جزئی، بخش My Orders) |
| **آپدیت کانفیگ‌ها** | ادغام دستی | **مهاجرت خودکار (Auto-Migration) فایل‌های YAML** |
| **جستجوی تیم (`/team`)** | ناقص | **جستجوی واقعی از طریق چت و وضعیت هوشمند** |
| **جوایز Billford** | فقط آیتم | **آیتم + اجرای کامند کنسول** |
| **همگام‌سازی بین سروری** | افزونه پولی | **Redis Pub/Sub داخلی و اختیاری** |
| **مدیریت دستورات** | ثابت | **روشن/خاموش، Alias و پرمیشن در `config.yml`** |
| **نمایش قیمت روی آیتم** | ساده | **PacketEvents زنده + تایمر بدون لرزش Amethyst** |
| **اندرچست** | ۳ ردیف پیش‌فرض | **۶ ردیف (۵۴ اسلات) دائمی + مشاهده آفلاین** |
| **دیتابیس** | SQLite/MySQL ساده | **MariaDB + MySQL + SQLite (WAL) + MongoDB** |

---

## 🧩 ماژول‌های اصلی پلاگین

| ماژول | امکانات کلیدی |
| :--- | :--- |
| **💰 اقتصاد و شارد** | `/balance`، `/pay` (پشتیبانی آفلاین و مالیات)، `/baltop`، `/shards`، `/shardpay`، دفترچه `/transactions`. شروع کاملاً امن با `$0` و `0` شارد (`STARTING-BALANCE: 0.0`، `STARTING-SHARDS: 0`). |
| **📈 فروش و قیمت پویا** | منوی `/sell` (با پشتیبانی شالکر)، `/sellmulti` (۹ دسته × ۲۰ سطح)، `/sellhistory` قابل مرتب‌سازی، `/worth [hand]` و تغییر/بازگشت پویای قیمت‌ها. |
| **🛒 شاپ و چست‌شاپ** | منوی `/shop` تمیز ۲۷ اسلاته، Shard Shop دو صفحه‌ای (۹ اسپانر + ۶ ابزار Amethyst)، منوی تایید بدون بسته شدن برای خرید سریع توتم، و `/shopchest` فیزیکی. |
| **🏛️ حراجی و سفارش خرید** | سیستم کامل `/ah` و `/orders` همراه با Escrow، تحویل جزئی، بخش **My Orders** و بازگشت خودکار وجه. |
| **⛏️ ابزارهای Amethyst** | **دریل ۳×۳**، **تبر درخت‌زن**، **تبر فروش**، **بیل ۳×۳**، **سطل آب‌خشک‌کن** و **بوستر ۴ برابری شارد** با تایمر زنده ۲۴ ساعته بدون لرزش در دست. |
| **🛡️ تیم و هوم‌ها** | سیستم هوشمند `/team` (وقتی بدون تیم هستید فقط دستورات مجاز باز می‌شوند)، دسترسی‌های دقیق، خاموش/روشن PvP، دکمه هوشمند SetHome/Home، جستجو و تغییر نام `/homes`. |
| **🧭 ناوبری، TPA و مناطق** | سیستم کامل `/tpa`، `/tpahere`، `/tpaccept`، `/tpadeny`، `/tpacancel`، `/tpauto` (وارماپ ۵ ثانیه، بررسی حرکت و کامبت، ActionBar زنده)، `/rtp`، `/portal`، `/setrtpzone`، `/setnohome`، `/warp`، `/spawn` و `/afk`. |
| **⚔️ PvP و Bounty** | تنظیم ضریب دمیج End Crystal و Respawn Anchor، ضد Stasis Chamber، تگ کامبت، `/bounty` و تاریخچه `/killhistory`. |
| **🎒 امکانات و ظاهر** | اندرچست ۶ ردیفه دائمی (`/enderchestsee`)، تریدر چرخشی **Billford**، `/keyall`، `/store`، `/nightvision` و `/phantom` با LuckPerms، ClearLag، اسکوربورد انیمیشنی بدون اعداد قرمز و **۸ زبان**. |

---

## 🛍️ چیدمان دقیق `/shop` (مطابق ویدیو)

منوی `/shop` دقیقاً با **ساختار ۲۷ اسلاته تمیز و بدون شیشه‌های اضافی** طراحی شده است:

- **منوی اصلی (`27` اسلات):** ۵ دسته‌بندی متمرکز در ردیف دوم (`11` تا `15`):
  - اسلات `11` — **End** (`END_STONE`)
  - اسلات `12` — **Nether** (`NETHERRACK`)
  - اسلات `13` — **Gear** (`TOTEM_OF_UNDYING`)
  - اسلات `14` — **Food** (`COOKED_BEEF`)
  - اسلات `15` — **Shard Shop** (`AMETHYST_SHARD`)
  - اسلات `16` — **Blocks** (پیش‌فرض `ENABLED: false`، قابل فعال‌سازی در `shop.yml`)
- **منوی هر دسته‌بندی (`27` اسلات):** ۹ آیتم منظم در ردیف دوم (`9` تا `17`)، بازگشت در اسلات `18` و دکمه‌های صفحه قبل/بعد در `19` و `26`.
- **Shard Shop (۲ صفحه):**
  - **صفحه ۱ (`9` تا `17`):** اسپانرهای `PIG`، `COW`، `ZOMBIE`، `SPIDER`، `SKELETON`، `CREEPER`، `ZOMBIFIED_PIGLIN`، `BLAZE` و `IRON_GOLEM`.
  - **صفحه ۲ (`10` تا `15`):** ۶ ابزار Amethyst (`DRILL`، `AXE`، `SELLAXE`، `SHOVEL`، `BUCKET`، `BOOSTER`) با تایمر زنده ۲۴ ساعته.
- **منوی تایید خرید (`27` اسلات):** کم‌کردن `64/10/1` (`9–11`)، پیش‌نمایش (`13`)، اضافه‌کردن `1/10/max` (`15–17`)، لغو (`21`) و تایید (`23`) — بعد از خرید باز می‌ماند تا خرید پشت‌سرهم توتم راحت باشد.

---

## ⌨️ لیست کامل دستورات و پرمیشن‌ها (۶۲ دستور)

تمامی دستورات در `config.yml` قابل فعال/غیرفعال‌سازی، تغییر Alias و تغییر پرمیشن LuckPerms هستند.

<details open>
<summary><strong>💰 اقتصاد و شارد (۶ دستور)</strong></summary>

| دستور | نام مستعار | پرمیشن | توضیح |
| :--- | :--- | :--- | :--- |
| `/balance [player]` | `bal`, `money` | — | مشاهده موجودی پول خود یا دیگران |
| `/pay <player> <amount>` | — | — | انتقال پول (پشتیبانی آفلاین) |
| `/baltop` | `balancetop` | — | رده‌بندی ثروتمندترین بازیکنان |
| `/shards [player]` | — | — | مشاهده تعداد شارد |
| `/shardpay <player> <amount>` | — | — | انتقال شارد به بازیکن دیگر |
| `/transactions` | — | — | تاریخچه تراکنش‌های پول و شارد |

</details>

<details>
<summary><strong>🛒 بازار، فروشگاه و معامله (۹ دستور)</strong></summary>

| دستور | نام مستعار | پرمیشن | توضیح |
| :--- | :--- | :--- | :--- |
| `/sell` | — | — | منوی فروش آیتم‌ها و شالکرها |
| `/sellmulti` | `sellmultiplier`, `multi` | — | مشاهده پیشرفت ضریب فروش ۹ دسته |
| `/sellhistory` | — | — | تاریخچه فروش قابل مرتب‌سازی |
| `/worth [hand]` | `price`, `prices` | — | مشاهده قیمت و ضریب پویای آیتم‌ها |
| `/shop` | — | — | فروشگاه اصلی و Shard Shop |
| `/store` | — | — | نمایش لینک فروشگاه سرور |
| `/billford` | — | — | منوی تریدر چرخشی Billford |
| `/ah` | `auction`, `auctionhouse` | — | حراجی بازیکنان |
| `/orders` | `order` | — | سفارش‌های خرید و بخش My Orders |

</details>

<details>
<summary><strong>🛡️ تیم، PvP و اجتماعی (۷ دستور)</strong></summary>

| دستور | نام مستعار | پرمیشن | توضیح |
| :--- | :--- | :--- | :--- |
| `/team` | `teams`, `clan` | — | مدیریت تیم (وضعیت‌محور) |
| `/bounty [player] [amount]` | `bounties` | — | مشاهده یا گذاشتن جایزه سر |
| `/stats [player]` | `profile` | — | مشاهده پروفایل و آمار بازیکن |
| `/leaderboards` | `lb`, `top` | — | لیدربوردها با پیش‌نمایش Top-5 |
| `/killhistory` | `kds` | — | تاریخچه کیل و دث |
| `/settings` | `prefs` | — | تنظیمات شخصی بازیکن |
| `/language` | `lang`, `locale` | — | انتخاب زبان (۸ زبان داخلی) |

</details>

<details>
<summary><strong>🧭 ناوبری، هوم‌ها و TPA (۱۴ دستور)</strong></summary>

| دستور | نام مستعار | پرمیشن | توضیح |
| :--- | :--- | :--- | :--- |
| `/rtp` | `randomtp` | — *(بای‌پس: `economy.rtp.bypass`)* | تلپورت تصادفی با کول‌داون |
| `/spawn` | — | — | تلپورت به اسپاون |
| `/afk` | — | — | تلپورت به آرنای AFK |
| `/homes` | `home` | — *(اسلات: `economy.home.slot.2/5/10`)* | مدیریت و تغییر نام هوم‌ها |
| `/sethome [name]` | — | — | ثبت هوم جدید |
| `/delhome <name>` | — | — | حذف هوم |
| `/tpa <player>` | — | — | درخواست تلپورت به بازیکن |
| `/tpahere <player>` | — | — | درخواست آوردن بازیکن پیش خود |
| `/tpaccept [player]` | `tpaaccept` | — | قبول درخواست TPA |
| `/tpadeny [player]` | `tpdeny` | — | رد درخواست TPA |
| `/tpacancel [player]` | — | — | لغو درخواست ارسالی TPA |
| `/tpauto` | — | `economy.command.tpauto` | قبول خودکار TPA (با ActionBar زنده) |
| `/warp [name]` | `warps` | — | تلپورت به وارپ‌های سرور |
| `/findplayer <player>` | `fp` | `economy.command.findplayer` | پیدا کردن بازیکن (مخصوص رنک‌ها) |

</details>

<details>
<summary><strong>🧰 کاربردی و اطلاعات (۹ دستور)</strong></summary>

| دستور | نام مستعار | پرمیشن | توضیح |
| :--- | :--- | :--- | :--- |
| `/nightvision` | `nv` | `economy.command.nightvision` | روشن/خاموش دید در شب (LuckPerms) |
| `/phantom` | — | `economy.command.phantom` | خاموش/روشن اسپاون فانتوم (LuckPerms) |
| `/rules` | — | — | منوی قوانین سرور |
| `/info` | `guide` | — | منوی راهنما و اطلاعات سرور |
| `/help` | `?` | — | راهنمای تعاملی |
| `/media` | — | — | لینک‌های مدیا و کریتورها |
| `/discord` | — | — | لینک دیسکورد سرور |
| `/twitter` | — | — | لینک توییتر/X سرور |
| `/keyall` | — | — | زمان باقی‌مانده تا رویداد Keyall |

</details>

<details>
<summary><strong>🛠️ پنل مدیریت ادمین — همه با پرمیشن <code>economy.admin</code> (۱۷ دستور)</strong></summary>

| دستور | نام مستعار | توضیح |
| :--- | :--- | :--- |
| `/economycore <subcommand>` | `ec`, `donutcore` | `reload`، `wand`، `amethyst`، `givespawner`، `setworth`، `nextbillford`، `keyall`، `clearlag`، `wipe`، `transactions`، `kds`، `crystalDamage`، `anchorDamage`، `saveProfiles`، `saveTeams`، `setSpawnLocation`، `setAfkLocation`، `spawnnpc billford` |
| `/economy` | `eco`, `balmanager`, `moneymanager` | مدیریت موجودی بازیکنان |
| `/shardmanager` | — | مدیریت شارد بازیکنان |
| `/profilemanager` | `pm` | مشاهده و مدیریت پروفایل (`view <player>`) |
| `/teammanager` | `tm` | مدیریت ادمینی تیم‌ها |
| `/bountymanager` | `bm` | مدیریت ادمینی bountyها |
| `/shopchest` | — | ساخت، حذف و لیست چست‌شاپ‌ها |
| `/enderchestsee <player>` | `ecsee` | مشاهده/ویرایش اندرچست ۶ ردیفه (آنلاین/آفلاین) |
| `/setspawn` | — | تنظیم اسپاون سرور |
| `/setafk` | — | تنظیم نقطه AFK |
| `/setafkarena` | `setafkloc`, `setafklocation` | تنظیم موقعیت آرنای AFK |
| `/portal` | `portals` | مدیریت پورتال‌های RTP و AFK |
| `/setrtpzone` | — | تعریف منطقه RTP |
| `/setnohome` | — | تعریف منطقه ممنوعیت SetHome |
| `/warpmanager` | — | مدیریت وارپ‌های سرور |
| `/cuboid` | — | مدیریت مناطق مکعبی |
| `/spawnstash` | — | مدیریت استش و بازیابی آیتم‌ها |

</details>

---

## 🏷️ پلیس‌هولدرهای PlaceholderAPI

| دسته | پلیس‌هولدرها |
| :--- | :--- |
| **اقتصاد** | `%economy_nicestMoney%` · `%economy_money%` · `%economy_money_short%` · `%economy_shards%` · `%economy_shards_formatted%` |
| **مبارزه و آمار** | `%economy_kills%` · `%economy_deaths%` · `%economy_kd%` · `%economy_killstreak%` · `%economy_highest_killstreak%` |
| **فعالیت** | `%economy_playtime%` · `%economy_blocks_placed%` · `%economy_blocks_broken%` · `%economy_mobs_killed%` |
| **اجتماعی** | `%economy_team%` · `%economy_team_members%` · `%economy_bounty%` · `%economy_bounty_raw%` · `%economy_in_combat%` · `%economy_chat_color%` |
| **لیدربورد** | `%economy_lb_<stat>_<pos>_name%` · `%economy_lb_<stat>_<pos>_value%` |

---

## 🗄️ دیتابیس و همگام‌سازی بین‌سروری

تنظیمات در فایل `database.yml`:
- **SQLite** *(پیش‌فرض)* — بدون نیاز به تنظیمات اضافه، با **HikariCP** و حالت **WAL**.
- **MariaDB** *(پیشنهادی برای سرور اصلی)* — درایور بومی `3.3.3` لود خودکار از طریق `plugin.yml`.
- **MySQL** — درایور بومی `8.3.0` لود خودکار با پولینگ HikariCP.
- **MongoDB** — پشتیبانی کامل از سرور مستقل یا Atlas.
- **Redis Pub/Sub** *(اختیاری)* — فعال‌سازی با `REDIS.ENABLED: true`.

---

## 🚀 نصب سریع و بیلد از سورس

### پیش‌نیازها
- **Java 17+** (پیشنهاد: Temurin)
- **Maven 3.9+** *(فقط برای بیلد از سورس)*
- **افزونه‌های پیشنهادی:** `Vault`، `LuckPerms`، `PlaceholderAPI`، `PacketEvents`

### نصب روی سرور
1. فایل `EconomyCore-1.0.0.jar` را از **[آخرین نسخه (Release)](https://github.com/ParhamAl/EconomyCore/releases/latest)** دانلود کنید.
2. فایل را داخل پوشه `plugins/` سرور قرار دهید.
3. سرور را یک بار اجرا کنید تا تمام **۲۱ فایل کانفیگ و زبان** ساخته شوند.
4. فایل‌های `database.yml`، `config.yml`، `shop.yml`، `worth.yml` و `scoreboard.yml` را تنظیم کنید.
5. دستور `/economycore reload` را بزنید (یا سرور را ریستارت کنید).

### بیلد از سورس

</div>

<div dir="ltr">

```bash
git clone https://github.com/ParhamAl/EconomyCore.git
cd EconomyCore
mvn clean test package
```

</div>

<div dir="rtl">

خروجی نهایی در مسیر `target/EconomyCore-1.0.0.jar` ساخته می‌شود. (**۳۰/۳۰ تست JUnit 5 موفق** + **تست زنده ۱۰۰ بازیکن فیک با TPS ثابت 20.0 و صفر خطا**)

</div>

---

<div align="center">

<p>
  <a href="CONTRIBUTING.md">راهنمای مشارکت (CONTRIBUTING)</a> · <a href="SECURITY.md">گزارش امنیتی (SECURITY)</a> · <a href="LICENSE">لایسنس MIT</a>
</p>

<br />

⭐ **اگر این پروژه به کارتان آمد، لطفاً با دادن ستاره (Star) از آن حمایت کنید!**

</div>
