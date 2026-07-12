import { nextTick, onMounted, onUnmounted, type Ref } from 'vue'
import { gsap } from 'gsap'

type MotionGroup = {
  selector: string
  x?: number
  y?: number
  delay?: number
  duration?: number
  stagger?: number
}

const defaultGroups: MotionGroup[] = [
  { selector: '.page-head, .page-banner, .hero', y: 14 },
  { selector: '.stat-card, .metric-card, .feature-chip', y: 18, stagger: 0.05, delay: 0.05 },
  { selector: '.section, .table-card, .create-card, .tab-bar, .filter-bar', y: 16, stagger: 0.04, delay: 0.12 },
]

function prefersReducedMotion() {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export function usePageIntro(root: Ref<HTMLElement | null>, groups: MotionGroup[] = defaultGroups) {
  let ctx: ReturnType<typeof gsap.context> | undefined

  onMounted(async () => {
    await nextTick()
    if (!root.value || prefersReducedMotion()) return

    ctx = gsap.context(() => {
      groups.forEach((group) => {
        const targets = gsap.utils.toArray<HTMLElement>(group.selector)
        if (targets.length === 0) return

        gsap.from(targets, {
          autoAlpha: 0,
          x: group.x ?? 0,
          y: group.y ?? 12,
          duration: group.duration ?? 0.46,
          delay: group.delay ?? 0,
          stagger: group.stagger ?? 0.04,
          ease: 'power2.out',
          clearProps: 'transform,opacity,visibility',
        })
      })
    }, root.value)
  })

  onUnmounted(() => {
    ctx?.revert()
  })
}

export function useScopedListMotion(root: Ref<HTMLElement | null>) {
  const tweens: gsap.core.Tween[] = []

  onUnmounted(() => {
    tweens.forEach((tween) => tween.kill())
    tweens.length = 0
  })

  return async (selector: string) => {
    await nextTick()
    if (!root.value || prefersReducedMotion()) return

    const targets = Array.from(root.value.querySelectorAll<HTMLElement>(selector))
    if (targets.length === 0) return

    const tween = gsap.fromTo(
      targets,
      { autoAlpha: 0, y: 12 },
      {
        autoAlpha: 1,
        y: 0,
        duration: 0.34,
        stagger: 0.035,
        ease: 'power2.out',
        overwrite: 'auto',
        clearProps: 'transform,opacity,visibility',
      },
    )
    tweens.push(tween)
  }
}
