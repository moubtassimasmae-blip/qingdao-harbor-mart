import { reactive } from 'vue'

/**
 * Tiny cross-component workspace store.
 *
 * The espresso sidebar, the top header (global search + notification bell) and the
 * dashboard all need a few shared bits of state. Keeping them here avoids
 * prop-drilling through the app shell without adding a full state library.
 */
export const workspace = reactive({
  /** Global search box value — filters the catalog and the orders table. */
  search: '',
  /** Live count of products + orders matching `search`, shown in the header. */
  searchMatches: 0,
  /** Notification feed (low-stock + pending-restock) shown by the header bell. */
  notifications: [],
  /** Whether the current notification feed has been marked as read. */
  notificationsRead: false,
  /** Off-canvas sidebar visibility on narrow screens. */
  sidebarOpen: false
})

/** Toggle the off-canvas sidebar (mobile only). */
export function toggleSidebar() {
  workspace.sidebarOpen = !workspace.sidebarOpen
}

/** Close the off-canvas sidebar after a navigation tap. */
export function closeSidebar() {
  workspace.sidebarOpen = false
}

/** Replace the notification feed (called by the dashboard after each data load). */
export function setNotifications(list) {
  const next = Array.isArray(list) ? list : []
  const changed =
    next.length !== workspace.notifications.length ||
    next.some((n, i) => n.text !== (workspace.notifications[i] || {}).text)
  workspace.notifications = next
  // A fresh batch of alerts un-reads the bell so the badge reappears.
  if (changed) workspace.notificationsRead = false
}

/** Mark the current notification feed as read so the badge is hidden. */
export function markNotificationsRead() {
  workspace.notificationsRead = true
}

/** Record how many products + orders match the current search term. */
export function setSearchMatches(count) {
  workspace.searchMatches = Number(count) || 0
}

/** Clear the global search box (used by the header reset button). */
export function clearSearch() {
  workspace.search = ''
}
