import { useCallback, useEffect, useRef, useState } from 'react'

function cerez(ad) {
  const c = document.cookie.split('; ').find((x) => x.startsWith(ad + '='))
  return c ? decodeURIComponent(c.slice(ad.length + 1)) : ''
}

export async function api(yol, { yontem = 'GET', govde, dosya } = {}) {
  const basliklar = {}
  let body
  if (yontem !== 'GET') basliklar['X-XSRF-TOKEN'] = cerez('XSRF-TOKEN')
  if (dosya) {
    body = new FormData()
    body.append('dosya', dosya)
  } else if (govde !== undefined) {
    basliklar['Content-Type'] = 'application/json'
    body = JSON.stringify(govde)
  }
  let yanit
  try {
    yanit = await fetch('/api' + yol, { method: yontem, headers: basliklar, body })
  } catch {
    throw new Error('Sunucuya ulaşılamadı. Bağlantını kontrol edip tekrar dene.')
  }
  const metin = await yanit.text()
  let veri = null
  try {
    veri = metin ? JSON.parse(metin) : null
  } catch {
    veri = null
  }
  if (!yanit.ok) {
    if (yanit.status === 401 && !yol.startsWith('/hesap/')) window.dispatchEvent(new Event('oturum-bitti'))
    const hata = new Error(veri?.mesaj ?? 'İstek tamamlanamadı. Biraz sonra tekrar dene.')
    hata.kod = yanit.status
    throw hata
  }
  return veri
}

export const gonder = (yol, govde) => api(yol, { yontem: 'POST', govde })
export const koy = (yol, govde) => api(yol, { yontem: 'PUT', govde })
export const sil = (yol) => api(yol, { yontem: 'DELETE' })

/** Bir adresten veri okur; yol değişince ya da yenile() çağrılınca tekrar okur. */
export function useVeri(yol) {
  const [durum, setDurum] = useState({ veri: null, hata: null })
  const sira = useRef(0)
  const yenile = useCallback(async () => {
    if (!yol) return
    const no = ++sira.current
    try {
      const veri = await api(yol)
      if (no === sira.current) setDurum({ veri, hata: null })
    } catch (h) {
      if (no === sira.current) setDurum((d) => ({ veri: d.veri, hata: h.message }))
    }
  }, [yol])
  useEffect(() => {
    setDurum({ veri: null, hata: null })
    yenile()
  }, [yenile])
  return { ...durum, yenile }
}

/** Düğme işlemleri: çift tıklamayı engeller, hatayı döndürür. */
export function useIslem() {
  const [mesgul, setMesgul] = useState(false)
  const [hata, setHata] = useState(null)
  const calistir = async (is) => {
    if (mesgul) return false
    setMesgul(true)
    setHata(null)
    try {
      await is()
      return true
    } catch (h) {
      setHata(h.message)
      return false
    } finally {
      setMesgul(false)
    }
  }
  return { mesgul, hata, setHata, calistir }
}
