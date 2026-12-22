package com.sonicglass.app.ui

/** All user-facing text (Vietnamese). Kept in one place so a translation can be added later. */
object Txt {
    const val tagline = "MUSIC, THROUGH GLASS"

    // Navigation
    const val navLibrary = "Thư viện"
    const val navSearch = "Tìm kiếm"
    const val navPlaylists = "Danh sách"
    const val navSettings = "Cài đặt"

    // Library sections
    const val sectionSongs = "Bài hát"
    const val sectionArtists = "Nghệ sĩ"
    const val sectionAlbums = "Album"
    const val sectionFavorites = "Yêu thích"
    const val sectionRecents = "Gần đây"

    // Generic
    const val back = "Quay lại"
    const val more = "Thêm tùy chọn"
    const val cancel = "Hủy"
    const val ok = "OK"
    const val create = "Tạo"
    const val save = "Lưu"
    const val delete = "Xóa"
    const val retry = "Thử lại"
    const val refresh = "Quét lại thư viện"
    const val sort = "Sắp xếp"
    const val unknownError = "Đã xảy ra lỗi không xác định"
    const val unknownTitle = "Không có tiêu đề"

    // Permission
    const val permissionTitle = "Cho phép truy cập nhạc"
    const val permissionBody =
        "Sonic Glass cần quyền đọc file âm thanh để hiển thị và phát nhạc trên máy của bạn. " +
            "Nhạc không bao giờ rời khỏi thiết bị."
    const val permissionGrant = "Cấp quyền"
    const val permissionOpenSettings = "Mở cài đặt ứng dụng"
    const val permissionHint = "Nếu nút Cấp quyền không hiện hộp thoại, hãy mở cài đặt và bật quyền Nhạc và âm thanh."

    // States
    const val loadingLibrary = "Đang quét thư viện nhạc…"
    const val errorLibrary = "Không thể quét thư viện"
    const val emptyLibraryTitle = "Chưa tìm thấy bài hát"
    const val emptyLibraryBody =
        "Hãy chép file nhạc (mp3, m4a, flac…) vào bộ nhớ máy rồi bấm quét lại."
    const val emptyFavorites = "Bạn chưa yêu thích bài nào. Mở menu ⋮ của bài hát để thêm."
    const val emptyRecents = "Chưa có bài nào được phát gần đây."
    const val emptyArtists = "Chưa có nghệ sĩ nào."
    const val emptyAlbums = "Chưa có album nào."
    const val emptyCollection = "Danh sách này chưa có bài hát."

    // Songs / menus
    const val playAll = "Phát tất cả"
    const val shuffleAll = "Phát ngẫu nhiên"
    const val playNext = "Phát tiếp theo"
    const val addToQueue = "Thêm vào hàng đợi"
    const val addToFavorites = "Thêm vào yêu thích"
    const val removeFromFavorites = "Bỏ yêu thích"
    const val addToPlaylist = "Thêm vào danh sách phát"
    const val removeFromPlaylist = "Xóa khỏi danh sách phát"
    const val clearRecents = "Xóa lịch sử"
    fun songCount(n: Int) = "$n bài hát"

    // Sort
    const val sortTitle = "Tên bài hát"
    const val sortArtist = "Nghệ sĩ"
    const val sortNewest = "Mới thêm"
    const val sortDuration = "Thời lượng"

    // Search
    const val searchHint = "Tên bài hát, nghệ sĩ, album…"
    const val searchPrompt = "Nhập để tìm trong thư viện của bạn."
    const val searchNoResults = "Không có kết quả phù hợp."

    // Playlists
    const val playlistsTitle = "Danh sách phát"
    const val playlistNew = "Danh sách mới"
    const val playlistName = "Tên danh sách"
    const val playlistRename = "Đổi tên"
    const val playlistDelete = "Xóa danh sách"
    const val playlistsEmpty = "Chưa có danh sách phát nào. Tạo danh sách đầu tiên của bạn."
    const val choosePlaylist = "Chọn danh sách phát"
    const val alreadyInPlaylist = "Bài hát đã có trong danh sách"
    fun addedToPlaylist(name: String) = "Đã thêm vào \"$name\""
    fun confirmDeletePlaylist(name: String) = "Xóa danh sách \"$name\"? Bài hát vẫn còn trên máy."

    // Online
    const val navDiscover = "Khám phá"
    const val discoverTitle = "Khám phá"
    const val discoverSubtitle = "Nhạc online từ YouTube"
    const val noNetwork = "Không có kết nối mạng"
    fun netFailed(detail: String) = "Lỗi mạng: $detail"
    const val youtubeNeedsKey =
        "Cần khóa YouTube Data API miễn phí để tìm và nghe nhạc online. Vào Cài đặt để nhập (có hướng dẫn)."
    const val playbackError = "Không phát được bài này. Kiểm tra mạng hoặc thử bài khác."
    const val discoverEmpty = "Không có bài nào cho mục này."
    const val onlineResultsTitle = "Trực tuyến"
    const val localResultsTitle = "Trên máy"
    const val searchOnlineHint = "Gõ ít nhất 2 ký tự để tìm cả nhạc online, hoặc dán liên kết YouTube, Spotify, Apple Music, SoundCloud để phát."
    const val settingsOnlineSection = "Nhạc trực tuyến"
    const val youtubeKeyLabel = "Khóa YouTube Data API v3"
    const val youtubeKeyHelp =
        "Tạo khóa miễn phí: vào console.cloud.google.com, tạo dự án, bật YouTube Data API v3 rồi tạo khóa API. " +
            "Dán khóa vào đây; khóa chỉ lưu trên máy này. Hạn mức miễn phí khoảng 100 lượt tìm kiếm mỗi ngày."
    const val saved = "Đã lưu"
    const val attributionYouTube =
        "Nhạc online phát bằng trình phát chính thức của YouTube, Spotify, Apple Music và SoundCloud, theo điều khoản của từng dịch vụ."
    fun externalPlayerTitle(label: String) = "ĐANG PHÁT TỪ ${label.uppercase()}"
    const val openInYouTube = "Mở trong YouTube"

    const val externalNote =
        "Nhạc online chỉ phát khi màn hình bật và trình phát đang hiển thị. Spotify và Apple Music có thể chỉ phát " +
            "bản nghe thử ngắn nếu bạn chưa đăng nhập tài khoản của họ trong trình phát. " +
            "Nhạc trên máy vẫn phát nền bình thường."
    const val externalNoQueue = "Bài online không thêm vào hàng đợi được. Hãy chọn bài để phát."
    const val openLicense = "Xem giấy phép"
    const val openSource = "Mở trang bài hát"
    const val sourceOnline = "Trực tuyến"
    const val retryOnline = "Thử lại"
    const val loadingOnline = "Đang tải nhạc online…"
    const val errorOnline = "Không tải được nhạc online"
    const val buffering = "Đang tải…"

    // Player
    const val nowPlayingTitle = "Đang phát"
    const val pageNowPlaying = "Phát"
    const val pageQueue = "Hàng đợi"
    const val pageLyrics = "Lời bài hát"
    const val playerNotReady = "Trình phát chưa sẵn sàng, thử lại sau giây lát"
    const val playerConnectFailed = "Không thể kết nối dịch vụ phát nhạc"
    const val willPlayNext = "Sẽ phát tiếp theo"
    const val addedToQueue = "Đã thêm vào hàng đợi"
    const val play = "Phát"
    const val pause = "Tạm dừng"
    const val previous = "Bài trước"
    const val next = "Bài kế tiếp"
    const val shuffle = "Ngẫu nhiên"
    const val repeat = "Lặp lại"
    const val close = "Đóng"
    const val queueEmpty = "Hàng đợi trống."
    const val moveUp = "Lên"
    const val moveDown = "Xuống"
    const val removeFromQueue = "Xóa khỏi hàng đợi"

    // Lyrics
    const val lyricsNoneTitle = "Chưa có lời bài hát"
    const val lyricsNoneBody =
        "Sonic Glass không tự tạo lời bài hát. Hãy thêm file lời (.lrc có đồng bộ thời gian, hoặc .txt) " +
            "cho bài này. File .lrc cùng tên đặt cạnh file nhạc cũng được dùng nếu Android cho phép đọc."
    const val lyricsAdd = "Thêm file lời"
    const val lyricsAdded = "Đã thêm lời bài hát"
    const val lyricsInvalid = "Không đọc được file lời này"
    const val lyricsRemove = "Gỡ lời đã thêm"
    const val lyricsPlainNote = "Lời không có mốc thời gian nên không tự cuộn theo nhạc."

    // Settings
    const val settingsTitle = "Cài đặt"
    const val settingsSortSection = "Sắp xếp thư viện"
    const val settingsLibrarySection = "Thư viện"
    const val settingsNotifSection = "Thông báo phát nhạc"
    const val notifOn = "Đang bật"
    const val notifOff = "Đang tắt. Thông báo và điều khiển màn hình khóa có thể không hiện."
    const val notifOpenSettings = "Mở cài đặt thông báo"
    const val settingsAboutSection = "Giới thiệu"
    const val aboutBody =
        "Sonic Glass phát nhạc có sẵn trên máy bạn và nhạc online từ YouTube, Spotify, Apple Music và SoundCloud. " +
            "Ứng dụng không có tài khoản, không quảng cáo và không thu thập dữ liệu cá nhân."
    fun version(v: String) = "Phiên bản $v"
    fun scannedCount(n: Int) = "Đã tìm thấy $n bài hát trên máy"
}
