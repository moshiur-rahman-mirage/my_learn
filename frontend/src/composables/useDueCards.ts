import { ref } from 'vue'
import { flashcardsApi } from '../api'

const count = ref(0)

/**
 * Number of cards you've reviewed before that are due again, for the badge on "Flashcards" in the
 * sidebar (never-reviewed cards wait on the Flashcards page without nagging, as on the phone).
 */
export function useDueCards() {
  async function refresh() {
    try {
      count.value = (await flashcardsApi.due()).filter((c) => !c.newCard).length
    } catch {
      /* the badge is non-essential */
    }
  }
  return { count, refresh, set: (n: number) => (count.value = n) }
}
