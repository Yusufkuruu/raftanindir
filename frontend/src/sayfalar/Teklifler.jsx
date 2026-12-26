import { useState } from 'react'
import { Link } from 'react-router'
import { gonder, koy, useIslem, useVeri } from '../api.js'
import { Alan, Bos, Etiket, Hata, ISLEM_DURUMU, kalan, Pencere, tarih, TEKLIF_DURUMU, tl, Yukleme, zaman } from '../ortak.jsx'

const teklifMetni = (t) => (t.tur === 'SATIS' ? tl(t.fiyat) : t.tur === 'TAKAS' ? `"${t.takasKitabi}" ile takas` : 'Bağış isteği')

export function Teklifler() {
  const v = useVeri('/teklifler')
  const [sekme, setSekme] = useState('aldiklarim')
  const [karsi, setKarsi] = useState(null)
  const { mesgul, hata, calistir } = useIslem()
  const yap = (is) => calistir(async () => { try { await is() } finally { await v.yenile() } })
  const bekleyen = v.veri?.verdiklerim.filter((t) => t.durum === 'KARSI_TEKLIF').length ?? 0
  const liste = v.veri?.[sekme]
  return (
    <>
      <h1>Teklifler</h1>
      <div className="sekmeler" role="group" aria-label="Teklif listesi">
        <button aria-pressed={sekme === 'aldiklarim'} onClick={() => setSekme('aldiklarim')}>Gelen teklifler</button>
        <button aria-pressed={sekme === 'verdiklerim'} onClick={() => setSekme('verdiklerim')}>Verdiğim teklifler{bekleyen > 0 && <span className="sayac">{bekleyen}</span>}</button>
      </div>
      {!karsi && <Hata>{hata}</Hata>}
      <Yukleme {...v} />
      {liste?.length === 0 && (sekme === 'aldiklarim' ? <Bos yol="/ilanlarim" dugme="İlanlarımı gör">İlanlarına henüz teklif gelmedi.</Bos> : <Bos yol="/" dugme="Kitap ara">Henüz teklif vermedin.</Bos>)}
      <ul className="satirlar">
        {liste?.map((t) => {
          const satici = sekme === 'aldiklarim'
          return (
            <li key={t.teklifId}>
              <div>
                <h3><Link to={'/ilan/' + t.ilanId}>{t.kitapAd}</Link></h3>
                <p>{satici ? t.alici : 'Satıcı ' + t.satici}: <strong>{teklifMetni(t)}</strong>{t.tur === 'SATIS' && <span className="soluk"> (ilan fiyatı {tl(t.ilanFiyati)})</span>}</p>
                {t.karsiFiyat != null && <p>Karşı teklif: <strong>{tl(t.karsiFiyat)}</strong></p>}
                {t.not && <blockquote>{t.not}</blockquote>}
                <p><Etiket durum={t.durum} ad={TEKLIF_DURUMU[t.durum]} /> <span className="soluk">{['BEKLEMEDE', 'KARSI_TEKLIF'].includes(t.durum) ? kalan(t.sonGecerlilik) : zaman(t.olusturma)}</span></p>
              </div>
              <div className="dugmeler">
                {satici && t.durum === 'BEKLEMEDE' && (
                  <>
                    <button className="ana" disabled={mesgul} onClick={() => yap(() => gonder(`/teklifler/${t.teklifId}/yanit`, { yanit: 'KABUL' }))}>Kabul et</button>
                    {t.tur === 'SATIS' && !t.karsiTeklifVerildi && t.fiyat < t.ilanFiyati && <button disabled={mesgul} onClick={() => setKarsi(t)}>Karşı teklif ver</button>}
                    <button disabled={mesgul} onClick={() => yap(() => gonder(`/teklifler/${t.teklifId}/yanit`, { yanit: 'RET' }))}>Reddet</button>
                  </>
                )}
                {!satici && t.durum === 'KARSI_TEKLIF' && (
                  <>
                    <button className="ana" disabled={mesgul} onClick={() => yap(() => gonder(`/teklifler/${t.teklifId}/karsi-yanit`, { onay: true }))}>{tl(t.karsiFiyat)} kabul et</button>
                    <button disabled={mesgul} onClick={() => yap(() => gonder(`/teklifler/${t.teklifId}/karsi-yanit`, { onay: false }))}>Reddet</button>
                  </>
                )}
                {!satici && t.durum === 'BEKLEMEDE' && <button disabled={mesgul} onClick={() => yap(() => gonder(`/teklifler/${t.teklifId}/geri-cek`))}>Geri çek</button>}
                {t.durum === 'KABUL' && <Link className="dugme" to="/teslimler">Teslime git</Link>}
                <Link className="dugme" to={`/mesajlar/${t.ilanId}/${satici ? t.aliciId : t.saticiId}`}>Mesaj yaz</Link>
              </div>
            </li>
          )
        })}
      </ul>
      {karsi && <KarsiTeklif t={karsi} kapat={() => setKarsi(null)} mesgul={mesgul} hata={hata} gonder={async (fiyat) => { if (await yap(() => gonder(`/teklifler/${karsi.teklifId}/yanit`, { yanit: 'KARSI_TEKLIF', karsiFiyat: fiyat }))) setKarsi(null) }} />}
    </>
  )
}

function KarsiTeklif({ t, kapat, gonder, mesgul, hata }) {
  const [fiyat, setFiyat] = useState(Math.round((t.fiyat + t.ilanFiyati) / 2))
  return (
    <Pencere baslik="Karşı teklif ver" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); gonder(Number(fiyat)) }}>
        <p>{t.alici} {tl(t.fiyat)} önerdi, ilan fiyatın {tl(t.ilanFiyati)}. Her teklife bir kez karşı teklif verebilirsin.</p>
        <Alan ad="Karşı fiyatın (TL)"><input type="number" required step="0.01" min={t.fiyat} max={t.ilanFiyati} value={fiyat} onChange={(e) => setFiyat(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Karşı teklif ver</button>
      </form>
    </Pencere>
  )
}

export function Teslimler() {
  const v = useVeri('/teslimler')
  const [pencere, setPencere] = useState(null)
  const { mesgul, hata, setHata, calistir } = useIslem()
  const yap = async (is) => { if (await calistir(async () => { await is(); await v.yenile() })) setPencere(null) }
  const ac = (tur, t) => { setHata(null); setPencere({ tur, t }) }
  return (
    <>
      <h1>Teslimler</h1>
      {!pencere && <Hata>{hata}</Hata>}
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos yol="/teklifler" dugme="Tekliflere git">Kabul edilen teklifler burada teslime dönüşür.</Bos>}
      <ul className="satirlar">
        {v.veri?.map((t) => (
          <li key={t.islemId}>
            <div>
              <h3><Link to={'/ilan/' + t.ilanId}>{t.kitapAd}</Link></h3>
              <p>{t.benSatici ? 'Alıcı' : 'Satıcı'} {t.karsiTaraf}, <strong>{t.tur === 'SATIS' ? tl(t.tutar) : t.tur === 'TAKAS' ? `"${t.takasKitabi}" ile takas` : 'bağış'}</strong></p>
              <p><Etiket durum={t.durum} ad={ISLEM_DURUMU[t.durum]} /> <span className="soluk">{t.durum === 'DEVAM' ? `Kitap ${zaman(t.rezerveBitis)} tarihine kadar ayrıldı` : t.tamamlanma ? tarih(t.tamamlanma) : ''}</span></p>
              {t.durum === 'DEVAM' && (
                <>
                  {t.bulusma ? <p>Buluşma: <strong>{t.bulusma.yer}, {zaman(t.bulusma.zamani)}</strong> <span className="soluk">({{ ONERILDI: t.bulusma.benOnerdim ? 'karşı tarafın onayı bekleniyor' : 'onayın bekleniyor', ONAYLANDI: 'onaylandı', REDDEDILDI: 'reddedildi, yeni zaman önerin' }[t.bulusma.durum]})</span></p>
                    : <p>Henüz buluşma planlanmadı.</p>}
                  <p className="soluk">{t.benimOnayim ? 'Teslimi onayladın, karşı tarafın onayı bekleniyor.' : t.karsiOnay ? 'Karşı taraf teslimi onayladı. Kitap el değiştirdiyse sen de onayla.' : 'Kitap el değiştirince iki taraf da teslimi onaylar.'}</p>
                </>
              )}
              {t.verilenPuan != null && <p className="soluk">{t.benSatici ? 'Alıcının puanı' : 'Verdiğin puan'}: {t.verilenPuan} / 5</p>}
            </div>
            <div className="dugmeler">
              {t.durum === 'DEVAM' && (
                <>
                  {t.bulusma?.durum === 'ONERILDI' && !t.bulusma.benOnerdim && (
                    <>
                      <button className="ana" disabled={mesgul} onClick={() => yap(() => gonder(`/teslimler/${t.islemId}/bulusma/yanit`, { onay: true }))}>Buluşmayı onayla</button>
                      <button disabled={mesgul} onClick={() => yap(() => gonder(`/teslimler/${t.islemId}/bulusma/yanit`, { onay: false }))}>Bana uymuyor</button>
                    </>
                  )}
                  <button className={t.bulusma ? '' : 'ana'} onClick={() => ac('bulusma', t)}>{t.bulusma ? 'Başka zaman öner' : 'Buluşma öner'}</button>
                  {!t.benimOnayim && <button className={t.bulusma?.durum === 'ONAYLANDI' ? 'ana' : ''} onClick={() => ac('teslim', t)}>Teslimi onayla</button>}
                  <button onClick={() => ac('iptal', t)}>İptal et</button>
                </>
              )}
              {t.durum === 'TAMAMLANDI' && !t.benSatici && t.verilenPuan == null && <button className="ana" onClick={() => ac('puan', t)}>Satıcıyı değerlendir</button>}
              <Link className="dugme" to={`/mesajlar/${t.ilanId}/${t.karsiTarafId}`}>Mesaj yaz</Link>
            </div>
          </li>
        ))}
      </ul>
      {pencere?.tur === 'bulusma' && <BulusmaPenceresi t={pencere.t} kapat={() => setPencere(null)} mesgul={mesgul} hata={hata} kaydet={(b) => yap(() => koy(`/teslimler/${pencere.t.islemId}/bulusma`, b))} />}
      {pencere?.tur === 'puan' && <PuanPenceresi t={pencere.t} kapat={() => setPencere(null)} mesgul={mesgul} hata={hata} kaydet={(b) => yap(() => gonder(`/teslimler/${pencere.t.islemId}/degerlendir`, b))} />}
      {['teslim', 'iptal'].includes(pencere?.tur) && (
        <Pencere baslik={pencere.tur === 'teslim' ? 'Teslimi onayla' : 'Teslimi iptal et'} kapat={() => setPencere(null)}>
          <p>{pencere.tur === 'teslim' ? `"${pencere.t.kitapAd}" elden teslim ${pencere.t.benSatici ? 'edildi' : 'alındı'} mı? Onayın geri alınamaz.` : 'İlan yeniden yayına döner ve askıdaki teklifler tekrar sıraya girer.'}</p>
          <Hata>{hata}</Hata>
          <div className="dugmeler">
            <button className="ana" disabled={mesgul} onClick={() => yap(() => gonder(`/teslimler/${pencere.t.islemId}/${pencere.tur === 'teslim' ? 'onayla' : 'iptal'}`))}>{pencere.tur === 'teslim' ? 'Teslimi onayla' : 'İptal et'}</button>
            <button onClick={() => setPencere(null)}>Vazgeç</button>
          </div>
        </Pencere>
      )}
    </>
  )
}

const yerelGiris = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16)

function BulusmaPenceresi({ t, kapat, kaydet, mesgul, hata }) {
  const [yer, setYer] = useState(t.bulusma?.yer ?? '')
  const [z, setZ] = useState('')
  return (
    <Pencere baslik="Buluşma öner" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); kaydet({ yer, zamani: new Date(z).toISOString() }) }}>
        <Alan ad="Yer" ipucu="Kampüste kalabalık bir yer seç."><input required maxLength={160} list="yerler" value={yer} onChange={(e) => setYer(e.target.value)} /></Alan>
        <datalist id="yerler"><option value="Merkez kütüphane girişi" /><option value="Teknoloji Fakültesi kantini" /><option value="Bölüm danışması" /></datalist>
        <Alan ad="Tarih ve saat" ipucu={`En geç ${zaman(t.rezerveBitis)}`}><input required type="datetime-local" min={yerelGiris(new Date())} max={yerelGiris(new Date(t.rezerveBitis))} value={z} onChange={(e) => setZ(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Buluşma öner</button>
      </form>
    </Pencere>
  )
}

function PuanPenceresi({ t, kapat, kaydet, mesgul, hata }) {
  const [puan, setPuan] = useState(0)
  const [yorum, setYorum] = useState('')
  return (
    <Pencere baslik={`${t.karsiTaraf} nasıldı?`} kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); kaydet({ puan, yorum }) }}>
        <fieldset><legend>Puan</legend><div className="secenekler">{[1, 2, 3, 4, 5].map((n) => <label key={n}><input type="radio" name="puan" required checked={puan === n} onChange={() => setPuan(n)} /><span>{n}</span></label>)}</div></fieldset>
        <Alan ad="Yorum (isteğe bağlı)" ipucu="Yorumun satıcının ilanlarında adın olmadan görünür."><textarea rows={3} maxLength={500} value={yorum} onChange={(e) => setYorum(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Değerlendir</button>
      </form>
    </Pencere>
  )
}
