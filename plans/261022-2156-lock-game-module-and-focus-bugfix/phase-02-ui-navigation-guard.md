# Phase 02: UI & Navigation Guard

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Khóa toàn bộ lối vào Game từ UI màn hình Workspace và bảo vệ Navigation route `MainRouteGameHub`.

## Requirements
### Functional
- [ ] Trong `WorkspaceViewModel.kt`: Kiểm tra `BuildConfig.ENABLE_GAME_MODULE`, nếu `false` thì không đưa `WorkspaceModule.GAME` vào danh sách tile.
- [ ] Trong `MainNavGraph.kt`: Xử lý guard an toàn trong `entry<MainRouteGameHub>` (nếu bị tắt, tự động pop back tránh kẹt màn hình trắng).

## Files to Modify
- `app/src/main/java/io/legado/app/ui/workspace/WorkspaceViewModel.kt`
- `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`
