export function rafThrottle(callback) {
  let frameId = 0
  let lastArgs = []

  const throttled = (...args) => {
    lastArgs = args
    if (frameId) return

    frameId = window.requestAnimationFrame(() => {
      frameId = 0
      callback(...lastArgs)
    })
  }

  throttled.cancel = () => {
    if (!frameId) return
    window.cancelAnimationFrame(frameId)
    frameId = 0
  }

  return throttled
}

export function scheduleIdleTask(task, timeout = 120) {
  if (typeof window.requestIdleCallback === "function") {
    const id = window.requestIdleCallback(task, { timeout })
    return () => window.cancelIdleCallback?.(id)
  }

  const timer = window.setTimeout(task, 32)
  return () => window.clearTimeout(timer)
}
