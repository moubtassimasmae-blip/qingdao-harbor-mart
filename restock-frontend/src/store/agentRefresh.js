import { reactive } from 'vue'

/**
 * Tiny event store so the AI Restock Copilot can tell the dashboard / orders views
 * to reload their data after the agent mutates state (creates or cancels an order).
 */
export const agentRefresh = reactive({ tick: 0, lastAction: 'NONE' })

export function bumpAgentRefresh(action) {
  agentRefresh.tick += 1
  agentRefresh.lastAction = action || 'NONE'
}
