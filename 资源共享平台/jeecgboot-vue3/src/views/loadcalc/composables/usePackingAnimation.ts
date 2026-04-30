import { ref } from 'vue'
import gsap from 'gsap'

export function usePackingAnimation(
  placements: any[],
  onAddMesh: (placement: any) => void,
) {
  const currentStep = ref(0)
  const isPlaying = ref(false)
  const timeline = ref<gsap.core.Timeline | null>(null)

  function play() {
    if (isPlaying.value || placements.length === 0) return
    isPlaying.value = true
    timeline.value = gsap.timeline({
      onComplete: () => { isPlaying.value = false },
    })

    for (let i = currentStep.value; i < placements.length; i++) {
      timeline.value.call(() => {
        currentStep.value = i + 1
        onAddMesh(placements[i])
      }, [], i * 0.5)
    }
  }

  function pause() {
    timeline.value?.pause()
    isPlaying.value = false
  }

  function reset() {
    timeline.value?.kill()
    timeline.value = null
    currentStep.value = 0
    isPlaying.value = false
  }

  return {
    currentStep,
    isPlaying,
    play,
    pause,
    reset,
  }
}
