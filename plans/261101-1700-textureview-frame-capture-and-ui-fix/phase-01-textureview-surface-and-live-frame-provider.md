# Phase 01: Cấu Hình TextureView Surface & Live Frame Provider

## Mục tiêu
Cho phép ExoPlayer kết xuất khung hình lên `TextureView` thay vì `SurfaceView` để ứng dụng có thể lấy bitmap của khung hình đang phát với độ trễ <2ms và chi phí tài nguyên 0.

## Chi tiết thực hiện

### 1. Tạo tệp giao diện XML PlayerView
- Đường dẫn: `app/src/main/res/layout/view_exo_texture_player.xml`
- Cấu hình:
  ```xml
  <?xml version="1.0" encoding="utf-8"?>
  <androidx.media3.ui.PlayerView xmlns:android="http://schemas.android.com/apk/res/android"
      xmlns:app="http://schemas.android.com/apk/res-auto"
      android:id="@+id/exo_player_view"
      android:layout_width="match_parent"
      android:layout_height="match_parent"
      app:surface_type="texture_view"
      app:use_controller="false" />
  ```

### 2. Cập nhật `MediaPlayerRouteScreen.kt`
- Trong hàm tạo `mediaSurface`:
  - Thổi phồng (inflate) `view_exo_texture_player.xml`.
  - Ép kiểu `playerView.videoSurfaceView` thành `android.view.TextureView`.
  - Cung cấp lambda `frameProvider: () -> Bitmap?` cho `MediaPlayerViewModel`:
    ```kotlin
    val frameProvider: () -> Bitmap? = {
        val texture = playerView.videoSurfaceView as? TextureView
        if (texture != null && texture.isAvailable) {
            texture.bitmap
        } else {
            null
        }
    }
    viewModel.attachVideoFrameProvider(frameProvider)
    ```
- Khi `DisposableEffect` dispose: gọi `viewModel.detachVideoFrameProvider()`.
