export function getApiErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  const data = error?.response?.data

  if (data?.fieldErrors && typeof data.fieldErrors === 'object') {
    const messages = Object.values(data.fieldErrors).filter(Boolean)
    if (messages.length) return messages.join(' ')
  }

  if (typeof data?.message === 'string' && data.message.trim()) {
    return data.message
  }

  if (error?.response?.status === 401) {
    return 'Your session has expired. Please log in again.'
  }

  if (error?.response?.status === 403) {
    return 'You do not have permission to perform this action.'
  }

  if (!error?.response) {
    return 'Unable to reach the server. Check your connection and try again.'
  }

  return fallback
}
