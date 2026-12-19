# Device test checklist

**Nothing in this app has been tested on a physical device yet.** Use this list on the Galaxy A71 (Android 13) and mark each line. Report anything that fails with what you did and what you saw.

Test with a mix of files: some with album art, some without, mp3 and m4a/flac if you have them, a few with no artist tag, one very long title.

## A. Install and permissions
- [ ] APK installs; icon shows (emerald equalizer bars on dark).
- [ ] First launch shows the permission screen. "Cấp quyền" opens the system dialog.
- [ ] After allowing music access, the library loads (loading indicator, then songs).
- [ ] Notification permission is requested once.
- [ ] Deny music permission: the permission screen stays, "Mở cài đặt ứng dụng" opens app settings; granting there and returning loads the library.

## B. Library
- [ ] Songs / Artists / Albums / Favorites / Recent tabs all open.
- [ ] Song count looks right compared with your files.
- [ ] Album art appears where files have art; placeholder tile otherwise.
- [ ] Sort menu changes the order (title, artist, newest, duration); setting survives closing the app.
- [ ] Search finds by title, artist, album; shows "no results" and empty prompt states.
- [ ] Artist and album pages open and Back returns.

## C. Playback
- [ ] Tap a song: plays. Pause/resume work.
- [ ] Next / previous work. Previous after 3 s restarts the song.
- [ ] Seek bar: dragging does not jump back; time labels correct.
- [ ] Shuffle and repeat (off, all, one) behave correctly and persist after restart.
- [ ] A song reaching its end goes to the next one.
- [ ] Mini player appears, opens Now Playing, shows progress.

## D. Queue
- [ ] "Phát tiếp theo" inserts after the current song; "Thêm vào hàng đợi" appends.
- [ ] Queue page: tap jumps, up/down reorders, ✕ removes, current song highlighted.
- [ ] Removing the playing song moves on cleanly.

## E. Background, notification, lock screen
- [ ] Press Home: music keeps playing.
- [ ] Notification shows title, artist, art, play/pause, next, previous; each works.
- [ ] Lock the screen: lock-screen controls appear and work.
- [ ] Swipe the app away from Recents while playing: music continues. Pause then swipe away: service stops, notification disappears.
- [ ] Screen off for 10+ minutes: playback does not stop by itself.

## F. Interruptions and hardware
- [ ] Incoming call (or alarm): music pauses; resumes after (system dependent).
- [ ] Play audio in YouTube/other app: Sonic Glass pauses.
- [ ] Unplug wired headphones: pauses.
- [ ] Bluetooth: connect, play; headset play/pause/next/previous buttons work; disconnecting pauses.
- [ ] Volume buttons work.

## G. Favorites, recents, playlists
- [ ] Favorite from the ⋮ menu and from Now Playing; appears in Favorites; survives restart.
- [ ] Recent lists played songs, newest first; "Xóa lịch sử" clears.
- [ ] Create playlist, add songs (from ⋮ menu and "Danh sách mới" in the picker), rename, remove a song, delete playlist (with confirmation). All survive restart.
- [ ] Playlist containing a song you deleted from the phone does not crash.

## H. Lyrics
- [ ] Song with no lyrics: empty state with the explanation and "Thêm file lời".
- [ ] Add a `.lrc` file: lines highlight and auto-scroll with the music; tapping a line seeks.
- [ ] Add a plain `.txt`: shows text without highlighting and with the note.
- [ ] "Gỡ lời đã thêm" removes them.
- [ ] A same-name `.lrc` next to a song is picked up (may not work on Android 13: report what happens).
- [ ] Picking a non-lyrics file shows the "Không đọc được file lời này" message.

## I. UI and stability
- [ ] Looks right with status bar and gesture/3-button navigation (no content hidden).
- [ ] Rotate the phone (portrait to landscape and back): playback and screen state survive.
- [ ] Keyboard in Search does not hide the results.
- [ ] Large library (1000+ songs): scrolling is smooth, app starts in a few seconds.
- [ ] Android's Back button: closes Now Playing, then detail pages, then leaves the app.
- [ ] No crashes during 15 minutes of normal use. If one happens: Settings → About phone is not needed; just tell me what you were doing and the time.

## Result

Only after sections A to I pass on the A71 is it reasonable to call a build a release.
