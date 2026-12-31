import { useEffect, useState } from 'react'
import { Download, Smartphone } from 'lucide-react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>
}

export function InstallAppButton({ compact = false }: { compact?: boolean }) {
  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(null)
  const [installed, setInstalled] = useState(() =>
    typeof window !== 'undefined'
      ? window.matchMedia('(display-mode: standalone)').matches
      : false,
  )

  const isIos =
    typeof navigator !== 'undefined' &&
    /iPad|iPhone|iPod/.test(navigator.userAgent) &&
    !('MSStream' in window)

  useEffect(() => {
    const onBeforeInstall = (e: Event) => {
      e.preventDefault()
      setDeferredPrompt(e as BeforeInstallPromptEvent)
    }
    const onInstalled = () => {
      setInstalled(true)
      setDeferredPrompt(null)
      toast.success('ORBIT installed on your device!')
    }
    window.addEventListener('beforeinstallprompt', onBeforeInstall)
    window.addEventListener('appinstalled', onInstalled)
    return () => {
      window.removeEventListener('beforeinstallprompt', onBeforeInstall)
      window.removeEventListener('appinstalled', onInstalled)
    }
  }, [])

  if (installed) {
    return null
  }

  const handleInstall = async () => {
    if (deferredPrompt) {
      await deferredPrompt.prompt()
      const choice = await deferredPrompt.userChoice
      if (choice.outcome === 'accepted') {
        setDeferredPrompt(null)
      }
      return
    }
    if (isIos) {
      toast.info('On iPhone/iPad: tap Share (↑) in Safari, then "Add to Home Screen".')
      return
    }
    toast.info('Open your browser menu (⋮) and choose "Install ORBIT" or "Add to Home Screen".')
  }

  // Always show in Settings (compact=false); in header only show when browser exposes install prompt or on mobile
  if (compact && !deferredPrompt && !isIos) {
    return null
  }

  return (
    <Button
      size={compact ? 'sm' : 'default'}
      variant={compact ? 'outline' : 'default'}
      onClick={() => void handleInstall()}
    >
      {isIos ? <Smartphone className="h-3.5 w-3.5" /> : <Download className="h-3.5 w-3.5" />}
      {compact ? 'Install' : 'Install ORBIT app'}
    </Button>
  )
}
