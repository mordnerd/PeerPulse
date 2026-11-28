# PeerPulse User Manual

PeerPulse is a desktop application that connects junior students (mentees) with senior students (mentors) for course help. Mentees search for mentors, book a session, and read feedback afterward. Mentors list the courses they can teach, publish times they are free, and write feedback after a session. Administrators approve new mentors and keep the course list accurate.

## Starting the application

You need Java 21 and Maven. In a terminal, open the project folder and run:

```bash
mvn javafx:run
```

A window titled **PeerPulse** opens. Your accounts and sessions are saved in a file named `peerpulse.db` in that same folder. The next time you start the app from that folder, those accounts are still there.

The first launch also creates an administrator account and, if the course list is empty, these courses:

| Code | Title |
| --- | --- |
| EECS3311 | Software Design |
| EECS3101 | Design and Analysis of Algorithms |
| EECS2030 | Advanced Object Oriented Programming |
| MATH1013 | Applied Calculus |

## Accounts

| Role | How you get in | What you can do |
| --- | --- | --- |
| Mentee | Register, then log in immediately | Browse courses, search for mentors, book sessions, read feedback |
| Mentor | Register, then wait for an administrator to approve you | List courses you can teach, publish sessions, mark them complete, write feedback |
| Administrator | Use the built-in account below | Approve or reject mentors, add or delete courses |

Built-in administrator:

- Email: `admin@peerpulse.local`
- Password: `Admin123!`

## Create an account

On the login screen, choose **Create account**.

1. Choose **MENTEE** or **MENTOR**.
2. Enter your full name, email, and a password of at least 8 characters.
3. Academic year, major, skills, and certifications are optional here. You can fill them in later under **My Profile**. Separate skills with commas, for example `Java, SQL, Python`.
4. Mentors also see a box for previous courses and grades. That text is stored with the application so an administrator can review it. It is not edited later from **My Profile**.
5. Choose **Register**.

A mentee can log in as soon as registration succeeds. A mentor sees: “Application submitted. An administrator must approve it before you can log in.”

Choose **Back to login** to return to the sign-in screen.

If a mentor application is rejected, that person can register again with the same email. The new application goes back to the administrator for review.

## Log in and log out

Enter the email and password, then choose **Log in**. The window shows “Welcome” with your name and role, plus **Log out**.

You cannot log in while a mentor application is still waiting, or after it has been rejected, until you apply again.

After login, work is organized in tabs. The tabs you see depend on your role.

| Tab | Mentee | Mentor | Administrator |
| --- | --- | --- | --- |
| Applications | | | Yes |
| My Profile | Yes | Yes | |
| Search | Yes | Yes | |
| Courses | Yes | Yes | Yes |
| Sessions | Yes | Yes | |
| Feedback | Yes | Yes | |

## Mentees

### My Profile

Enter academic year, major, skills, and certifications, then choose **Save profile**. Major is required. Skills should be comma-separated so other people can filter on them in Search.

### Courses

**Browse courses** lists every course an administrator has published. This screen is read-only. Use it to see which subjects the platform covers. To find a person who teaches one of them, use Search.

### Search

**Find mentors** searches active mentors.

- Type a name, course code, course title, or skill, then choose **Search**. Leave the box empty to list mentors that match only the filters.
- **Any course** limits the list to mentors who signed up to teach that course.
- **Any skill** limits the list to mentors who listed that skill.
- The line under the filters shows how many people matched, or **No results - change search**.
- Select a person and choose **View peer details** to see year, major, skills, and courses.

Search does not book a session. After you find a mentor, open **Sessions** and book one of their open times.

### Sessions

**Book sessions** has two tables.

**Available mentorship sessions** lists future slots that no one has taken. Each row shows the mentor, start, end, and subject. Choose a row, then **Register for selected session**.

**My bookings** lists sessions you currently hold. Choose one and **Cancel selected booking** to give the slot back, as long as it has not started yet. You can book that same slot again afterward.

**Refresh** reloads both tables.

You cannot book a slot that another mentee already took. You also cannot hold two sessions whose times overlap. A session that ends at 11:00 and another that starts at 11:00 do not overlap.

### Feedback

**My Feedback** lists comments mentors have saved for you. Each entry shows the subject, the session start time, the mentor’s name, and the comment.

The list is loaded when you log in. After a mentor writes new feedback, log out and log back in to see it.

Until a mentor marks the session completed and saves a comment, this tab says you have no session feedback yet.

## Mentors

You must be approved before any of these steps work. Log in only after the administrator approves your application.

### My Profile

Same fields as a mentee. Major is required. The courses-and-grades text from registration stays on your application; this screen does not change it. Sign up for courses on the **Courses** tab instead.

### Courses

**Mentoring subjects** lists every course, with **Signed up** or **Not signed up**.

1. Select a course.
2. Choose **Sign up** to show that you can teach it. Mentees can then find you when they filter Search by that course.
3. Choose **Quit** to withdraw from a course you signed up for.

### Search

**Find mentees** works like the mentee search, aimed at active mentees. You can search by name, skill, major, or certification, and narrow the list with the skill filter. The course filter keeps mentees whose skills or major mention that course’s code or title.

### Sessions

**Manage availability** is where you publish times.

1. Pick a **Date**, a **Start time**, and a **Duration**.
2. Start times are every half hour. Durations are 30, 60, 90, or 120 minutes.
3. Choose **Publish session**.

The session must start in the future. You cannot publish a time that overlaps another session you already have open or booked. Back-to-back sessions are allowed: one may end at the same minute the next one starts.

**Your sessions** lists everything except slots you removed. Status is one of:

| Status | Meaning |
| --- | --- |
| AVAILABLE | Published and not booked. Mentees can take it. |
| BOOKED | A mentee registered. |
| COMPLETED | You marked it finished after it ended. Feedback can be written. |

Select a row to copy its date, start time, and duration into the form.

- **Update selected** changes an available session that has not started yet. Booked and completed sessions stay as they are.
- **Remove selected** takes an available session off the list. A booked session cannot be removed this way; the mentee cancels it.
- **Mark completed** is for a booked session, and only once the end time has been reached. The booking then appears on your **Feedback** tab.
- **Refresh** reloads the table.

The subject column shows **Mentorship session**. Publishing a slot does not attach it to one course.

### Feedback

After you mark a session completed, open **Feedback**.

1. Choose the completed booking. The list shows the start time, subject, and mentee.
2. Write a comment.
3. Choose **Save feedback**.

Each booking accepts one comment. After you save it, that booking leaves the list. If nothing is waiting, the screen says no completed bookings are waiting for feedback.

Leave the **Feedback** tab and open it again on a new login if you marked a session complete during this visit. The list is filled when you sign in.

## Administrators

Log in with `admin@peerpulse.local` and `Admin123!`.

### Applications

The top of the tab shows three counts:

- **Pending mentors** — applications you have not decided yet
- **Active users** — accounts that can log in (mentees, approved mentors, and administrators)
- **Open reports** — stored reports that are still unresolved. This version does not include a screen for filing a report, so this number stays at zero unless reports were added directly to the database.

**Pending mentor applications** shows the applicant’s name, email, year, major, skills, certifications, and transcript.

1. Select an application.
2. Choose **Approve** so that person can log in as a mentor, or **Reject** to turn the application down.
3. Choose **Refresh** if you want to reload the list.

A rejected mentor can submit a new application by registering again with the same email.

### Courses

**Manage course repository** is the course catalog everyone else browses.

1. Enter a code, a title, and an optional description.
2. Choose **Add course**. The code is saved in uppercase. It can be up to 20 characters and may contain letters, numbers, spaces, and hyphens. The code must be unique.
3. To remove a course, select it in the table and choose **Delete**.

## A full session, from publish to feedback

Use three accounts: the administrator, one approved mentor, and one mentee.

1. The mentor opens **Courses**, selects a course such as EECS3311, and chooses **Sign up**.
2. The mentor opens **Sessions**, chooses a later date and time, and chooses **Publish session**. The new row should show **AVAILABLE**.
3. The mentee opens **Search**, filters by that course, and confirms the mentor appears.
4. The mentee opens **Sessions**, selects the mentor’s slot, and chooses **Register for selected session**. The slot leaves the available table and appears under **My bookings**.
5. After the session’s end time, the mentor selects that row and chooses **Mark completed**.
6. The mentor logs out, logs back in, opens **Feedback**, selects the booking, writes a comment, and chooses **Save feedback**.
7. The mentee logs out, logs back in, and opens **Feedback** to read the comment.

## Messages you may see

| Message | What to do |
| --- | --- |
| Enter a valid email address. | Use an address that contains a name, `@`, and a domain. |
| Password must be at least 8 characters. | Choose a longer password. |
| Your mentor application is awaiting administrator approval. | Wait, or ask an administrator to approve it. |
| Your mentor application was not approved. | Register again with the same email to reapply. |
| Incorrect email or password. | Check both fields. Email is not case-sensitive. |
| Major is required. | Fill in major on **My Profile** before saving. |
| Select a course first. | Click a row in the course table, then use Sign up, Quit, or Delete. |
| A course with that code already exists. | Use a different course code. |
| The session must start in the future. | Pick a later date or start time. |
| You already have a session during this time. | Move the new slot so it does not overlap one you already published or booked. |
| This session is unavailable or has already been booked. | Choose another slot, or refresh the list. |
| You already have a booking that overlaps this session. | Cancel the other booking or pick a different time. |
| Only your upcoming bookings may be cancelled. | Sessions that have already started stay on your list. |
| A booked session may be completed only after its end time. | Wait until the session has ended, and complete only a booked session. |
| Enter feedback before saving. | Write a comment. A blank comment is not saved. |
| No results - change search | Clear a filter or try a different name, course, or skill. |
