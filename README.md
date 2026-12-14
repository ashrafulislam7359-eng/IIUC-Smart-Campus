# IIUC Smart Campus

**A campus app where the university office, professors and students all work in one place.**
The office sets up courses and class routines, professors post marks, exam dates and study files, and students see everything on their own dashboard and get a reminder 20 minutes before every class.

It is a working prototype with three login panels: **Student**, **Professor** and **Admin**.

> You can try it in one click, with nothing to install. See [Try the demo](#try-the-demo-no-install).

---

## Contents
1. [The idea in one minute](#the-idea-in-one-minute)
2. [Try the demo (no install)](#try-the-demo-no-install)
3. [Use it on your phone like an app](#use-it-on-your-phone-like-an-app)
4. [Notifications when the app is closed (the server)](#notifications-when-the-app-is-closed-the-server)
5. [Demo accounts](#demo-accounts)
6. [A full walkthrough: one day in the app](#a-full-walkthrough-one-day-in-the-app)
7. [What each panel does](#what-each-panel-does)
8. [How the app works inside](#how-the-app-works-inside)
9. [Run the Java desktop app](#run-the-java-desktop-app)
10. [Java app vs browser demo](#java-app-vs-browser-demo)
11. [Limits and ideas for the future](#limits-and-ideas-for-the-future)
12. [Project files](#project-files)
13. [বাংলায় সংক্ষেপে](#বাংলায়-সংক্ষেপে)

---

## The idea in one minute

Three kinds of people use the app. Each one signs in to a different panel.

| Who | Signs in with | What they mainly do |
|---|---|---|
| **Admin** (university office) | Admin ID and password | Creates student and professor accounts, courses and the weekly class routine. |
| **Professor** | Faculty ID and password | Enters CT and assignment marks, sets CT exam dates, uploads books and notes, sees what students submitted. |
| **Student** | Registration number and password | Sees the routine, marks, CT dates and documents, submits assignments, uses the cashless ID card. |

The important point: **all three panels share the same data**. When one person does something, the others see it.

```mermaid
flowchart LR
    A["Admin<br/>accounts, courses, routine"] --> D[("Shared data")]
    P["Professor<br/>marks, CT dates, documents"] --> D
    S["Student<br/>submissions"] --> D
    D --> SD["Student dashboard<br/>routine, marks, CT dates,<br/>documents, reminders"]
    D --> PD["Professor dashboard<br/>next class, today's CT,<br/>student submissions, reminders"]
```

Examples of this sharing:

- The admin adds a class to the routine, so the student and the professor of that course both see it, and both get a reminder before it starts.
- A professor saves a CT date, so it shows up on the dashboard of every student in that course.
- A student submits an assignment, so it shows up on that professor's dashboard.

---

## Try the demo (no install)

1. Download or clone this repository.
2. Open **`index.html`** in any browser (double-click it in your file manager). The app opens straight away on the sign-in screen.
3. Sign in with one of the [demo accounts](#demo-accounts).

Want a public link? Put the project on GitHub, then go to **Settings, Pages**, choose your main branch and the root folder. After a minute your demo is live at `https://<your-username>.github.io/<repository-name>/`.

The demo keeps its data in your browser. If you refresh the page, your changes stay. To start again, clear this site's data in the browser.

---

## Use it on your phone like an app

The web version is a **Progressive Web App (PWA)**. That means you can add it to your phone's home screen and open it like a normal app: full screen, its own icon, a bottom menu bar, and it still opens without internet.

**Important:** installing needs the page to be served over **https**. Opening `index.html` straight from the file manager is fine for trying the app, but the phone will not offer "Install" for a local file. Put the project on **GitHub Pages** (see above) and open that link on your phone.

### Install
- **Android (Chrome):** open the link, tap **Install app** in the top bar (or the browser menu, then **Install app** or **Add to Home screen**).
- **iPhone (Safari):** open the link, tap the **Share** button, then **Add to Home Screen**. Use Safari, other iPhone browsers cannot install it.

### Notifications
After you sign in, the app asks to **allow notifications**. Say yes. You can also tap **Turn on notifications** in the top bar, which sends a test message so you know it works.

You then get a notification on your phone for:

| Notification | Who gets it | When |
|---|---|---|
| **Class reminder** | Student and professor of that course | 20 minutes before the class. It names the room and the subject. |
| **CT reminder, day before** | Students (if the CT is published) and the professor | When the CT is tomorrow. |
| **CT reminder, 1 hour before** | Students and the professor | Within 60 minutes of the CT start. It names the date, time and room. |
| **New CT scheduled** | Students | As soon as a professor saves a CT date. It names the CT number, subject, date, time and room. It arrives straight away if the student's app is open on the same device, or the next time the student opens the app. |

Tapping a notification opens the app. On iPhone, notifications work only after the app is added to the Home Screen (iOS 16.4 or newer).

> **Please read:** on its own (no server), the notifications are created by the app on your phone, so they appear while the app is open or has just been put in the background. If the phone has fully closed the app, it cannot remind you. To get notifications even when the app is **completely closed**, run the included server. See the next section.

### Data on phones
On its own, the app stores data on each device. So the admin, the professor and the students would have to use the same device or browser to see each other's changes. With the included server (next section), everyone shares one copy of the data, on any phone.

---

## Notifications when the app is closed (the server)

Apps like WhatsApp can notify you even when they are closed because a **server** sends the message to your phone. A web page cannot do this by itself. So this project includes a small server, `server.js`, that does it.

### Without and with the server

| | Without the server | With the server |
|---|---|---|
| Notification when the app is open | Yes | Yes |
| Notification when the app is **closed** | No | **Yes** |
| Data shared between phones | No, each phone has its own copy | **Yes**, everyone sees the same data |
| Professor saves a CT, student's phone is told | Only on the same device | **Yes**, on any phone |
| What you need | Only static hosting such as GitHub Pages | A place to run Node.js (see below) |

### How it works

```mermaid
flowchart LR
    A["Phone app<br/>(Admin, Professor, Student)"] -- "saves data" --> S["server.js<br/>shared data + clock"]
    S -- "every 20 seconds:<br/>is a class or CT coming up?" --> S
    S -- "push message" --> P["Google, Apple or Mozilla<br/>push service"]
    P --> N["Phone shows the notification<br/>even if the app is closed"]
```

1. Every phone app saves its data to the server, so the server always knows the routine, courses and CT schedule.
2. When someone allows notifications, the phone gives the server a "delivery address" (a push subscription) for that user.
3. The server checks the clock every 20 seconds. When it is time, it sends a push message to the phones of the right people.
4. The phone wakes up the app's service worker (`sw.js`), which asks the server what to show and displays the notification. This works with the app closed.

### What gets sent, and when

| Notification | Who gets it | When |
|---|---|---|
| Class reminder | Students of the course and its professor | 20 minutes before the class. Names the room and the subject. |
| CT tomorrow | Students (if the CT is visible) and the professor | At 6:00 PM the day before. |
| CT starting soon | Same people | Within 60 minutes before the CT. |
| New CT scheduled or CT rescheduled | Students of the course | Straight away, when the professor saves or changes it. |

Times follow the campus time zone, which is Bangladesh time (UTC+6) unless you change `TZ_OFFSET_MIN`.

### Run it on your computer
You need [Node.js](https://nodejs.org) 18 or newer. No `npm install` is needed, the server uses no packages.

```
node server.js
```
Then open `http://localhost:3000`. This is good for testing the shared data. Phones need an **https** address for install and push, so see the next part.

### Put it online
Push messages need **https** and a server that stays awake. Any host that runs Node.js works, for example Render, Railway, Fly.io or your own VPS. In general:

1. Put this project in a GitHub repository.
2. Create a new "web service" on your host from that repository. Start command: `node server.js`.
3. Set the environment variables below.
4. Give the service a **persistent disk** and point `DATA_DIR` at it. Without one, the data (and the notification addresses) can be wiped each time the service restarts.
5. Open your https address on your phone, install the app, sign in and tap **Turn on notifications**.

Check your host's current free-plan rules before you choose. Many free plans put the service to sleep when nobody is using it, and a sleeping server cannot send reminders. If you use such a plan, a free "uptime" pinger that calls `/health` every few minutes keeps it awake. An always-on plan is more reliable.

If you host the web files on one site (for example GitHub Pages) and the server on another, open `index.html` and set the server address in `<meta name="api-base" content="https://your-server.example.com">`. The server allows this.

| Setting | Meaning | Default |
|---|---|---|
| `PORT` | Port the server listens on | `3000` (hosts usually set this for you) |
| `DATA_DIR` | Folder where data is stored | `./data` |
| `TZ_OFFSET_MIN` | Campus time zone, minutes from UTC | `360` (Bangladesh) |
| `VAPID_SUBJECT` | Your contact address, like `mailto:you@gmail.com` | `mailto:admin@example.com` (please change it, Apple may reject a fake one) |

### Check that it works
1. Open your https address on your phone and install the app (see above).
2. Sign in as a student and tap **Turn on notifications**, then allow them. The app says a test was sent.
3. **Close the app completely.** The test notification should still arrive.
4. For a real one, sign in as admin, add a class for today about 25 minutes from now, then close the app. About 20 minutes before the class, the student and the professor get a reminder.

On iPhone, notifications need iOS 16.4 or newer, and the app must be added to the Home Screen first. Tap the **Turn on notifications** button yourself (iPhone only asks after a tap).

### Please read: this is still a prototype
- **Anyone who can reach the server can read and change the data.** There is no real login on the server, and passwords are stored as plain text. Use it for a demo or a closed trial, not for real student records.
- **Two people editing at the same moment** can overwrite each other (the last save wins). The app refreshes from the server every 15 seconds to keep this rare.
- The whole data set is sent on each save, so uploading many large files will make it slow.
- Push delivery depends on Google, Apple and Mozilla's push services and on the phone's battery settings. Some phones delay or block notifications for apps that are closed. If reminders are late, check the phone's battery and notification settings for the installed app.

---

## Demo accounts

| Panel | ID | Password |
|---|---|---|
| Student | `C221001` | `1234` |
| Professor | `F-1001` | `prof123` |
| Admin | `admin` | `admin123` |

More accounts that already exist: students `C221002` and `C221003` (password `1234`), and professor `F-1002` (password `prof123`).
The two seeded courses are `CSE-3101 Data Structures` (taught by `F-1001`) and `CSE-3103 Database Systems` (taught by `F-1002`). All three students are in both.

---

## A full walkthrough: one day in the app

Follow these steps to see how the three panels work together. It takes about five minutes. Sign out and sign in again each time the role changes.

**1. Admin sets up a class**
Sign in as `admin`. Open **Routine**. Choose the course `CSE-3101`, tick today's day, set the start time to about **25 minutes from now** (for example, 14:25 if it is 14:00), choose a room and click **Add class**.

**2. Student gets a reminder**
Sign in as `C221001`. Keep the app open on the **Dashboard**. When the class is 20 minutes away, a message slides in: *"Reminder: you have a class in Room 204 for CSE-3101 - Data Structures. It starts in 20 minutes."* It is also saved in the **Reminders** list. The professor `F-1001` gets the same reminder.

**3. Professor sets a CT exam**
Sign in as `F-1001`. Open **CT schedule**. Pick the course, the CT number, a date, a time and a room, then click **Save and show to students**.

**4. Student sees the CT**
Sign in as `C221001` again. The **Dashboard** now lists the CT with its date, time and room.

**5. Professor enters marks**
As `F-1001`, open **Marks**. Choose the course. The scheduled CT appears with its date. Type a mark for each student (CT is out of 20, assignment out of 10) and click **Save marks**. The student sees the marks in **Marks**, with animated bars.

**6. Professor shares a file**
As `F-1001`, open **Documents**. Choose the course, choose a PDF, notes or slides file and click **Upload**. The student can now download it from **Documents**.

**7. Student submits an assignment**
As `C221001`, open **Submissions**. Pick the professor, then the course, choose a file and click **Submit**.

**8. Professor sees the submission**
As `F-1001`, open **Dashboard** to see the latest submissions, or open **Submissions** to see who has submitted and who has not, and download each file.

---

## What each panel does

### Student panel

| Tab | What you can do |
|---|---|
| **Dashboard** | See your cashless ID card, the next class, today's classes, your CT average, the CT exam schedule (date, time, room) and your reminders. |
| **Routine** | See your weekly class routine with room and professor. |
| **Marks** | See CT marks and assignment marks for each course. A CT only appears once it is scheduled or already marked. |
| **Documents** | Download books, notes and slides that your professors shared with your course. |
| **Submissions** | Submit an assignment or any other file to a professor. See everything you have submitted. |
| **Wallet** | See your cashless ID card, your balance and your transaction history. |

### Professor panel

| Tab | What you can do |
|---|---|
| **Dashboard** | See your next class with its room, any CT today (time and room), upcoming CTs, the latest student submissions and your reminders. |
| **Courses** | See the courses you are assigned to, with semester and number of students. |
| **Routine** | See the class routine for your own courses. |
| **Students** | See the student list of each course. |
| **Marks** | Submit and update CT marks and assignment marks. Only the CTs you have scheduled are shown. |
| **Documents** | Upload books, lecture notes, slides and other files for a course. Share or unshare each file. |
| **CT schedule** | Set the CT number, date, time and room. Hide, show or remove it later. |
| **Submissions** | See which students submitted something and which did not. Download the files. |
| **Wallet** | See your own cashless ID card, balance and transactions. |

### Admin panel

| Tab | What you can do |
|---|---|
| **Overview** | See totals for students, professors, courses, weekly classes, published CTs and rooms. |
| **Students** | Create, edit and delete student accounts (registration number, name, password, department, semester). |
| **Professors** | Create, edit and delete professor accounts (faculty ID, name, password, department). |
| **Departments** | Add or remove departments and semesters. |
| **Courses** | Create courses, assign a professor to each course and add or remove students. |
| **Routine** | Create, edit and delete weekly classes: pick a course, tick the days, set the time and choose a room. You can add new rooms. |
| **CT monitor** | See every professor's CT schedule and whether students can see it. |

The admin panel does not show any wallet or transaction data.

---

## How the app works inside

### 1. The data
Everything lives in one data store with these parts:

| Data | What it holds |
|---|---|
| Accounts | Students and professors: ID, name, password, department, semester (students only), wallet balance and transactions. |
| Courses | Code, title, department, semester, the assigned professor and the list of enrolled students. |
| Routine | One entry per class: course, day, start time, room. |
| CT schedule | Course, CT number (1 to 3), date, time, room and whether students can see it. |
| Marks | CT marks (out of 20) and assignment marks (out of 10) for each student in each course. |
| Documents | Files a professor uploaded for a course, and whether they are shared. |
| Submissions | Files a student sent to a professor, for a course. |

Because the panels all read and write this one store, a change made in one panel shows up in the others.

### 2. Rules the app follows
- A student only sees courses they are enrolled in. A professor only sees courses assigned to them.
- Registration numbers and faculty IDs must be unique.
- CT marks must be whole numbers from 0 to 20, assignment marks from 0 to 10.
- A professor can only enter CT marks for a CT they have scheduled for that course.
- The admin cannot book the same room at the same day and time for two different courses.
- Deleting a course also deletes its routine, CT schedule, documents and submissions. Deleting a student removes them from every course.

### 3. Reminders and notifications
Every 15 seconds, and again each time you come back to the app, it checks the classes and CT exams of the person who is signed in (students and professors, not the admin).

- **Class:** if a class starts in 1 to 20 minutes and has not been announced yet, the app shows a pop-up message, adds it to the **Reminders** list and sends a phone notification. Each class is announced once per day. The message names the room and the subject.
- **CT exam:** one reminder the day before, and one when the CT is within 60 minutes. Students only get reminders for CTs the professor has made visible.
- **New CT:** when a professor saves a CT date, students of that course get a "New CT scheduled" message the next time the app checks, which is straight away if their app is open on the same device. This only works on one device because the data is stored on the device itself.
- If you allowed notifications, the same message also arrives as a normal phone or computer notification (see [Use it on your phone](#use-it-on-your-phone-like-an-app)). Each notification is sent only once.
- With the server running, these notifications are sent by the server, so they also arrive when the app is closed (see [Notifications when the app is closed](#notifications-when-the-app-is-closed-the-server)).
- The Java app shows these as pop-up messages inside the app.

The first time you start the app it includes one class today that begins about 21 minutes later, so you can see a reminder soon. After that, add a class from the Admin panel as shown in the [walkthrough](#a-full-walkthrough-one-day-in-the-app).

### 4. Animations
The app is built to feel alive. The same set of animations is in both versions: the login background and card, a shake when the password is wrong, cards that rise one after another, table rows that slide in, numbers that count up, the CT average ring, mark bars that fill, the glowing NFC rings and moving shine on the ID card, hover and press effects on buttons, notification messages that slide in, and a smooth change when you sign in, sign out or switch between light and dark theme. The Java version draws all of this itself with a small animation engine built on `javax.swing.Timer`. The browser demo uses CSS animation.

### 5. Saving data
- **Java app:** saved to a file called `.iiuc_smart_campus.dat` in your home folder after every change. Delete that file to go back to the demo data.
- **Browser demo:** saved in your browser's local storage on that device.

---

## Run the Java desktop app

You need **JDK 11 or newer** (17 or 21 recommended). No other library is needed.

**Easiest:** double-click `run.bat` (Windows) or run `./run.sh` (Mac, Linux).

**By hand:**
```
javac -encoding UTF-8 IIUCSmartCampus.java
java IIUCSmartCampus
```

Not sure if Java is installed? Run `java -version` in a terminal. If it says the command is not found, install a JDK from [adoptium.net](https://adoptium.net).

---

## Java app vs browser demo

| | Java app (`IIUCSmartCampus.java`) | Browser demo (`index.html`) |
|---|---|---|
| Install needed | JDK 11+ | None |
| Looks and features | Same | Same |
| Data saved in | A file in your home folder | The browser |
| File upload limit | 8 MB | 1.5 MB |
| Upload and download | Normal file dialogs | Browser upload and download |

---

## Limits and ideas for the future

This is a prototype, so some things are simplified on purpose:

- **No server.** Data lives on one computer or in one browser. Two people on different computers do not see each other's changes live.
- **Passwords are stored as plain text** in the demo data. A real system needs a server, hashed passwords and proper login.
- **Without the server**, notifications appear only while the app is open or just in the background, and each device keeps its own data. **With the server** (`server.js`) both are solved, but the server has no real login yet and is only meant for demos and closed trials.
- **No email or SMS reminders.**
- **The wallet is view-only.** It shows the balance and history. There is no recharge, no bKash or Nagad link, no QR payment and no NFC card reader yet.
- **No attendance, library, bus or online exam features yet.**

Ideas for the next step: add a database and web server so everyone shares live data, hash the passwords, send real push or email reminders, connect the wallet to payment services, and add attendance and a library.

---

## Project files

```
IIUC-Smart-Campus/
  index.html             The web app. Open it to run it, no install
  manifest.webmanifest   Lets phones install it as an app
  sw.js                  Service worker: works offline, shows notifications
  server.js              Node.js server: shared data + push notifications (no packages needed)
  package.json           Lets hosts start the server with npm start
  .gitignore             Keeps the server's data folder out of Git
  icon-192.png           App icons (home screen and notifications)
  icon-512.png
  icon-maskable-512.png
  apple-touch-icon.png   Icon for iPhone
  IIUCSmartCampus.java   Java desktop app, all the source code in one file
  README.md              This file
  run.bat                One-click launcher for Windows
  run.sh                 One-click launcher for Mac and Linux
```

---

## বাংলায় সংক্ষেপে

**IIUC Smart Campus** একটি ক্যাম্পাস অ্যাপের প্রোটোটাইপ, যেখানে তিনটি আলাদা লগইন প্যানেল আছে: **স্টুডেন্ট**, **প্রফেসর** ও **অ্যাডমিন**। তিনটি প্যানেল একই ডেটা ব্যবহার করে, তাই একজন কিছু করলে অন্যরা সেটা সাথে সাথে দেখতে পায়।

- **অ্যাডমিন:** স্টুডেন্ট ও প্রফেসরের অ্যাকাউন্ট, কোর্স এবং সাপ্তাহিক ক্লাস রুটিন তৈরি করে। রুটিনে কোন কোর্স সপ্তাহের কোন কোন দিন, কয়টায় এবং কোন রুমে হবে তা সিলেক্ট করা যায়।
- **প্রফেসর:** CT ও অ্যাসাইনমেন্টের মার্কস দেয়, CT-র তারিখ, সময় ও রুম ঠিক করে, বই ও লেকচার নোট আপলোড করে এবং কোন স্টুডেন্ট কী জমা দিয়েছে তা দেখে।
- **স্টুডেন্ট:** রুটিন, মার্কস, CT-র সময়সূচি ও ডকুমেন্ট দেখে ও ডাউনলোড করে, প্রফেসরের কাছে অ্যাসাইনমেন্ট জমা দেয় এবং ক্যাশলেস আইডি কার্ড ও ওয়ালেট দেখে।
- **রিমাইন্ডার ও নোটিফিকেশন:** ক্লাস শুরুর ২০ মিনিট আগে স্টুডেন্ট ও প্রফেসর দুজনেই নোটিফিকেশন পান, কোন রুমে কোন সাবজেক্টের ক্লাস আছে। CT-র আগের দিন এবং CT শুরুর ১ ঘণ্টার মধ্যেও নোটিফিকেশন আসে। প্রফেসর CT-র তারিখ ঠিক করলে স্টুডেন্টরা "New CT scheduled" নোটিফিকেশন পান (একই ডিভাইসে)।
- **মোবাইলে অ্যাপের মতো:** GitHub Pages-এ (https লিংকে) খুলে ব্রাউজার মেনু থেকে "Add to Home screen" বা "Install app" দিলে ফোনে অ্যাপের মতো ব্যবহার করা যায়। শুধু স্ট্যাটিক হোস্টিংয়ে নোটিফিকেশন অ্যাপ খোলা থাকলে বা সবে ব্যাকগ্রাউন্ডে গেলে আসে। অ্যাপ পুরো বন্ধ থাকলেও নোটিফিকেশন পেতে এবং সব ফোনে একই ডেটা দেখতে সাথে দেওয়া `server.js` সার্ভারটি (Node.js) অনলাইনে চালাতে হবে। সার্ভার ছাড়া প্রতিটি ফোনের ডেটা আলাদা থাকে।

**চালানোর নিয়ম:** কিছু ইনস্টল না করে দেখতে `index.html` ব্রাউজারে খুলুন। Java অ্যাপ চালাতে `run.bat` (Windows) বা `run.sh` (Mac, Linux) চালান। উপরের [Demo accounts](#demo-accounts) টেবিলের ID ও পাসওয়ার্ড দিয়ে লগইন করুন।
