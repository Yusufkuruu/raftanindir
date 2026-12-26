import { createContext, useContext, useEffect, useRef } from 'react'
import { Link } from 'react-router'

export const Oturum = createContext(null)
export const useOturum = () => useContext(Oturum)

export const KITAP_DURUMU = { YENI_GIBI: 'Yeni gibi', IYI: 'İyi', ORTA: 'Orta', YIPRANMIS: 'Yıpranmış' }
export const DURUM_ACIKLAMA = {
  YENI_GIBI: 'Not ve çizik yok',
  IYI: 'Az not ya da çizik var',
  ORTA: 'Çok not var, kapak yıpranmış',
  YIPRANMIS: 'Cilt gevşek ya da sayfa eksik',
}
export const TUR = { SATIS: 'Satış', TAKAS: 'Takas', BAGIS: 'Bağış' }
export const ILAN_DURUMU = {
  TASLAK: 'Taslak', YAYINDA: 'Yayında', REZERVE: 'Ayrıldı', INCELEMEDE: 'İncelemede', KAPANDI: 'Kapandı', KALDIRILDI: 'Kaldırıldı',
}
export const TEKLIF_DURUMU = {
  BEKLEMEDE: 'Yanıt bekliyor', KARSI_TEKLIF: 'Karşı teklif', KABUL: 'Kabul edildi', REDDEDILDI: 'Reddedildi',
  ASKIDA: 'Askıda', SURESI_DOLDU: 'Süresi doldu', GERI_CEKILDI: 'Geri çekildi',
}
export const ISLEM_DURUMU = { DEVAM: 'Teslim bekliyor', TAMAMLANDI: 'Teslim edildi', IPTAL: 'İptal edildi' }
export const SEBEP = {
  YANLIS_BILGI: 'Bilgiler yanlış', KORSAN_KOPYA: 'Korsan ya da fotokopi', UYGUNSUZ_ICERIK: 'Uygunsuz içerik',
  DOLANDIRICILIK: 'Dolandırıcılık şüphesi', DIGER: 'Diğer',
}
const RENK = {
  YAYINDA: 'iyi', KABUL: 'iyi', TAMAMLANDI: 'iyi', ONAYLANDI: 'iyi', KARSILANDI: 'iyi',
  BEKLEMEDE: 'dikkat', KARSI_TEKLIF: 'dikkat', DEVAM: 'dikkat', REZERVE: 'dikkat', INCELEMEDE: 'dikkat', ACIK: 'dikkat',
}

const para = new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 2 })
export const tl = (s) => (s == null ? '' : para.format(s) + ' TL')
export const tarih = (z) => new Date(z).toLocaleDateString('tr-TR', { day: 'numeric', month: 'long', year: 'numeric' })
export const zaman = (z) => new Date(z).toLocaleString('tr-TR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
export function kalan(z) {
  const dk = Math.round((new Date(z) - Date.now()) / 60000)
  if (dk <= 0) return 'süresi doldu'
  if (dk < 60) return `${dk} dakika kaldı`
  if (dk < 48 * 60) return `${Math.round(dk / 60)} saat kaldı`
  return `${Math.round(dk / 1440)} gün kaldı`
}
export const ilanFiyati = (i) => (i.tur === 'SATIS' ? (i.fiyat == null ? 'Fiyat yok' : tl(i.fiyat)) : i.tur === 'TAKAS' ? 'Takas' : 'Ücretsiz')

export const Etiket = ({ durum, ad }) => <span className={'etiket ' + (RENK[durum] ?? 'sonuk')}>{ad}</span>

export const Hata = ({ children }) => (children ? <p className="hata" role="alert">{children}</p> : null)

export function Yukleme({ veri, hata, yenile }) {
  if (hata && !veri) return <div className="bos"><p>{hata}</p><button onClick={yenile}>Tekrar dene</button></div>
  if (!veri) return <p className="soluk" role="status">Yükleniyor…</p>
  return null
}

export const Bos = ({ children, yol, dugme }) => (
  <div className="bos"><p>{children}</p>{yol && <Link className="dugme" to={yol}>{dugme}</Link>}</div>
)

export function Pencere({ baslik, kapat, children }) {
  const ref = useRef(null)
  useEffect(() => {
    const d = ref.current
    if (!d.open) d.showModal()
    return () => d.close()
  }, [])
  return (
    <dialog ref={ref} aria-label={baslik} onCancel={(e) => { e.preventDefault(); kapat() }} onMouseDown={(e) => e.target === ref.current && kapat()}>
      <div className="pencere">
        <div className="pencere-bas"><h2>{baslik}</h2><button type="button" className="yalin" onClick={kapat}>Kapat</button></div>
        {children}
      </div>
    </dialog>
  )
}

export const Alan = ({ ad, ipucu, children }) => (
  <label className="alan"><span>{ad}</span>{children}{ipucu && <small>{ipucu}</small>}</label>
)

export function Puan({ satici }) {
  if (satici.guvenSkoru == null) return <span className="soluk">Henüz değerlendirme yok</span>
  return <span>{para.format(satici.guvenSkoru)} / 5 <span className="soluk">({satici.degerlendirmeSayisi} değerlendirme)</span></span>
}

const SIRTLAR = ['petrol', 'kirmizi', 'hardal', 'lacivert', 'mor', 'yesil', 'turkuaz', 'gece']
export const sirtRengi = (id) => SIRTLAR[id % SIRTLAR.length]

/** Raf: her kitap bir sırt. İlanı olmayan kitap rafta boş yer olarak görünür. */
export function Raf({ kitaplar, secili, sec, dersKodu }) {
  return (
    <div className="raf-kaydir">
      <ul className="raf" aria-label="Kitap rafı">
        {kitaplar.map(({ kitap, ilanSayisi, dersler }) => (
          <li key={kitap.kitapId}>
            <button
              type="button"
              className={`sirt ${ilanSayisi ? sirtRengi(kitap.kitapId) : 'yok'}`}
              style={{ height: 190 + ((kitap.kitapId * 37) % 5) * 11 }}
              aria-pressed={secili === kitap.kitapId}
              onClick={() => sec(secili === kitap.kitapId ? null : kitap.kitapId)}
              title={kitap.ad}
              aria-label={`${kitap.ad}, ${ilanSayisi ? ilanSayisi + ' ilan' : 'ilan yok'}`}
            >
              <span className="sirt-ad">{kitap.ad}</span>
              <span className="sirt-etiket">{(dersler.find((d) => d.dersKodu === dersKodu)?.dersKodu ?? dersler[0]?.dersKodu ?? '').replace('-', '\n')}</span>
            </button>
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Fotoğraf yoksa kitabın sırt renginde sade kapak: listede ders kodu, ayrıntıda kitap adı yazar. */
export function Kapak({ ilan, kitap = ilan.kitap, fotograf = ilan?.kapakFotografi, buyuk }) {
  if (fotograf) return <img className="kapak" src={`/api/fotograflar/${fotograf}`} alt={kitap.ad + ' fotoğrafı'} loading="lazy" />
  return <div className={'kapak ' + sirtRengi(kitap.kitapId)} aria-hidden="true">{buyuk ? <span>{kitap.ad}</span> : <span className="sirt-etiket">{ilan.dersKodu.replace('-', '\n')}</span>}</div>
}

export function IlanSatiri({ ilan }) {
  return (
    <li className="ilan">
      <Kapak ilan={ilan} />
      <div className="ilan-orta">
        <h3><Link to={'/ilan/' + ilan.ilanId}>{ilan.kitap.ad}</Link></h3>
        <p>{ilan.kitap.yazar}{ilan.kitap.baski ? `, ${ilan.kitap.baski}. baskı` : ''}</p>
        <p className="soluk">{ilan.dersKodu} dersi için, durumu: {KITAP_DURUMU[ilan.kitapDurumu]?.toLocaleLowerCase('tr')}</p>
        <p className="soluk">Satıcı {ilan.satici.adSoyad}{ilan.satici.guvenSkoru != null && `, ${para.format(ilan.satici.guvenSkoru)} / 5`}</p>
      </div>
      <strong className="fiyat">{ilanFiyati(ilan)}</strong>
    </li>
  )
}
