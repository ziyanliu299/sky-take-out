const TOKEN_KEY = 'sky_customer_token'
const NAME_KEY = 'sky_customer_name'

export const session = {
  get token() { return localStorage.getItem(TOKEN_KEY) },
  get name() { return localStorage.getItem(NAME_KEY) || '' },
  get signedIn() { return !!localStorage.getItem(TOKEN_KEY) },
  save(data) {
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(NAME_KEY, data.username)
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(NAME_KEY)
  }
}

/**
 * Calls the backend and unwraps the {code, msg, data} envelope. A rejected
 * request throws with the server's own sentence, which the views display
 * without rewording.
 */
export async function api(path, options = {}) {
  const headers = { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers }
  if (session.token) headers.Authorization = `Bearer ${session.token}`

  let response
  try {
    response = await fetch(path, { ...options, headers })
  } catch {
    throw new Error('Cannot reach the server. Is the backend running?')
  }

  if (response.status === 401 || response.status === 403) {
    session.clear()
    location.hash = '#/login'
    throw new Error('Please sign in again.')
  }

  let result
  try {
    result = await response.json()
  } catch {
    throw new Error(`The server returned an unreadable response (${response.status})`)
  }

  if (result.code !== 1) throw new Error(result.msg || `Request failed (${response.status})`)
  return result.data
}

export const json = data => JSON.stringify(data)

/**
 * Formats an amount as US dollars. Prices arrive from MySQL DECIMAL columns,
 * which Jackson serialises as numbers, so they need both the symbol and two
 * decimal places before they are shown.
 */
export function money(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? '$' + amount.toFixed(2) : '$0.00'
}
