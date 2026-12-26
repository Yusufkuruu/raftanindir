import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router'
import { gonder, useIslem, useVeri } from '../api.js'
import { Bos, Hata, Yukleme, zaman } from '../ortak.jsx'

export function Mesajlar() {
  const v = useVeri('/mesajlar')
  return (
    <div className="dar">
      <h1>Mesajlar</h1>
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos yol="/" dugme="Kitap ara">Henüz mesajın yok. Bir ilanı açıp satıcıya soru sorabilirsin.</Bos>}
      <ul className="satirlar">
        {v.veri?.map((g) => (
          <li key={g.ilanId + '-' + g.karsiTarafId}>
            <div>
              <h3><Link to={`/mesajlar/${g.ilanId}/${g.karsiTarafId}`}>{g.karsiTaraf}</Link>{g.okunmamis > 0 && <span className="sayac">{g.okunmamis}</span>}</h3>
              <p className="soluk">{g.kitapAd}</p>
              <p className="tek-satir">{g.sonMesaj}</p>
            </div>
            <span className="soluk">{zaman(g.zaman)}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}

export function Gorusme() {
  const { ilanId, karsiId } = useParams()
  const yol = `/mesajlar/${ilanId}/${karsiId}`
  const v = useVeri(yol)
  const [metin, setMetin] = useState('')
  const { mesgul, hata, calistir } = useIslem()
  const son = useRef(null)
  const { yenile } = v
  useEffect(() => {
    const t = setInterval(() => document.visibilityState === 'visible' && yenile(), 4000)
    return () => clearInterval(t)
  }, [yenile])
  const sayi = v.veri?.mesajlar.length
  useEffect(() => { son.current?.scrollIntoView({ block: 'end' }) }, [sayi])
  if (!v.veri) return <Yukleme {...v} />
  return (
    <div className="dar">
      <h1>{v.veri.karsiTaraf}</h1>
      <p>Konu: <Link to={'/ilan/' + ilanId}>{v.veri.kitapAd}</Link></p>
      <ol className="sohbet" aria-live="polite">
        {sayi === 0 && <li className="soluk">Kitabın durumu ya da buluşma yeri hakkında ilk mesajı yaz.</li>}
        {v.veri.mesajlar.map((m) => <li key={m.mesajId} className={m.benim ? 'benim' : ''}><p>{m.metin}</p><small>{zaman(m.zaman)}{m.benim && m.okundu ? ', okundu' : ''}</small></li>)}
        <li ref={son} className="son" aria-hidden="true" />
      </ol>
      <Hata>{hata}</Hata>
      <form className="mesaj-yaz" onSubmit={(e) => { e.preventDefault(); calistir(async () => { await gonder(yol, { metin }); setMetin(''); await yenile() }) }}>
        <input aria-label="Mesajın" required maxLength={1000} value={metin} onChange={(e) => setMetin(e.target.value)} placeholder="Mesajını yaz" />
        <button className="ana" disabled={mesgul}>Gönder</button>
      </form>
    </div>
  )
}
