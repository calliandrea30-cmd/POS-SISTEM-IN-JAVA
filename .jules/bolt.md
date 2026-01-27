## 2024-05-23 - Redundant I/O and Service Re-instantiation
**Learning:** The application re-instantiates `DataService` in `MainController` every time a modal closes, preventing effective instance-level caching. Additionally, `generateReceiptId` performs a full file parse twice (once via `getDailyStats`) for every transaction.
**Action:** Use static fields for caching in `DataService` to persist state across instances, and remove redundant file reads in critical paths.
