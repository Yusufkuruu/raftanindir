import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { gonder, koy, sil, useIslem, useVeri } from '../api.js'
import { Alan, Bos, Etiket, Hata, KITAP_DURUMU, Pencere, tarih, tl, useOturum, Yukleme, zaman } from '../ortak.jsx'

export function Bildirimler() {
  const v = useVeri('/bildirimler')
  const { yenile } = useOturum()
  useEffect(() => { if (v.veri?.some((b) => !b.okundu)) gonder('/bildirimler/okundu').then(yenile).catch(() => {}) }, [v.veri, yenile])
  return (
    <div className="dar">
      <h1>Bildirimler</h1>
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos>Teklif, mesaj ve teslim haberleri burada birikir. Aynısı e-postana da gelir.</Bos>}
      <ul className="satirlar">
        {v.veri?.map((b) => <li key={b.bildirimId} className={b.okundu ? '' : 'yeni'}><div>{b.baglanti ? <Link to={b.baglanti}>{b.icerik}</Link> : b.icerik}</div><span className="soluk">{zaman(b.zaman)}</span></li>)}
      </ul>
    </div>
  )
}

export function Derslerim() {
  const { ben } = useOturum()
  const tum = useVeri('/dersler')
  const benim = useVeri('/derslerim')
  const [secili, setSecili] = useState(null)
  const [ara, setAra] = useState('')
  const [kaydedildi, setKaydedildi] = useState(false)
  const { mesgul, hata, calistir } = useIslem()
  useEffect(() => { if (benim.veri) setSecili(new Set(benim.veri.filter((d) => d.donem.donemId === ben.donem?.donemId).map((d) => d.ders.dersKodu))) }, [benim.veri, ben.donem?.donemId])
  const gecmis = benim.veri?.filter((d) => d.durum === 'TAMAMLADI') ?? []
  const liste = useMemo(() => {
    const s = ara.toLocaleLowerCase('tr')
    return tum.veri?.filter((d) => (d.dersKodu + ' ' + d.ad).toLocaleLowerCase('tr').includes(s)) ?? []
  }, [tum.veri, ara])
  const degistir = (kod) => { const y = new Set(secili); y.has(kod) ? y.delete(kod) : y.add(kod); setSecili(y); setKaydedildi(false) }
  if (!ben.donem) return <Bos>Açık dönem yok. Yönetici yeni dönemi açınca ders seçebilirsin.</Bos>
  return (
    <div className="dar">
      <h1>Derslerim</h1>
      <p>{ben.donem.ad} döneminde aldığın dersleri işaretle. Dönem bitince zorunlu kitapların için satış önerisi hazırlarız.</p>
      {!(tum.veri && secili) ? <Yukleme veri={null} hata={tum.hata ?? benim.hata} yenile={() => { tum.yenile(); benim.yenile() }} /> : (
        <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await koy('/derslerim', { dersKodlari: [...secili] }); setKaydedildi(true) }) }}>
          <Alan ad="Listede ara"><input type="search" value={ara} onChange={(e) => setAra(e.target.value)} placeholder="Ders kodu ya da adı" /></Alan>
          <div className="ders-listesi">{liste.map((d) => <label key={d.dersKodu} className="onay"><input type="checkbox" checked={secili.has(d.dersKodu)} onChange={() => degistir(d.dersKodu)} /><span><strong>{d.dersKodu}</strong> {d.ad}</span></label>)}</div>
          <Hata>{hata}</Hata>
          {kaydedildi && <p className="bilgi" role="status">Derslerin kaydedildi.</p>}
          <button className="ana" disabled={mesgul}>{secili.size} dersi kaydet</button>
        </form>
      )}
      {gecmis.length > 0 && <section><h2>Tamamladıkların</h2><ul>{gecmis.map((d) => <li key={d.ders.dersKodu + d.donem.donemId}>{d.ders.dersKodu} {d.ders.ad} <span className="soluk">{d.donem.ad}</span></li>)}</ul></section>}
    </div>
  )
}

export function Taleplerim() {
  const v = useVeri('/talepler')
  const { mesgul, hata, calistir } = useIslem()
  const ad = { ACIK: 'Açık', KARSILANDI: 'Karşılandı', KAPANDI: 'Kapandı' }
  return (
    <div className="dar">
      <h1>Taleplerim</h1>
      <Hata>{hata}</Hata>
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos yol="/" dugme="Kitap ara">Aradığın kitabın ilanı yoksa talep bırak, çıkınca haber verelim.</Bos>}
      <ul className="satirlar">
        {v.veri?.map((t) => (
          <li key={t.talepId}>
            <div>
              <h3><Link to={'/ara?q=' + encodeURIComponent(t.kitap.ad)}>{t.kitap.ad}</Link></h3>
              <p>{t.ustFiyat ? `En çok ${tl(t.ustFiyat)}` : 'Her fiyat'}, şu an {t.yayindakiIlan} ilan var</p>
              <p><Etiket durum={t.durum} ad={ad[t.durum]} /> <span className="soluk">{tarih(t.olusturma)}</span></p>
            </div>
            {t.durum === 'ACIK' && <button disabled={mesgul} onClick={() => calistir(async () => { await sil('/talepler/' + t.talepId); await v.yenile() })}>Talebi kapat</button>}
          </li>
        ))}
      </ul>
    </div>
  )
}

export function Oneriler() {
  const v = useVeri('/oneriler')
  const git = useNavigate()
  const [secili, setSecili] = useState(null)
  const { mesgul, hata, calistir } = useIslem()
  return (
    <div className="dar">
      <h1>Satış önerileri</h1>
      <p>Biten dönemde aldığın derslerin zorunlu kitapları. Onayladığın kitap hemen ilana dönüşür.</p>
      {!secili && <Hata>{hata}</Hata>}
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos yol="/derslerim" dugme="Derslerimi gör">Bekleyen önerin yok. Öneriler dönem bitince, seçtiğin derslere göre hazırlanır.</Bos>}
      <ul className="satirlar">
        {v.veri?.map((o) => (
          <li key={o.oneriId}>
            <div><h3>{o.kitap.ad}</h3><p className="soluk">{o.dersKodu} {o.dersAdi}, {o.donem}</p><p>İyi durumdaysa önerilen fiyat <strong>{tl(o.onerilenFiyat)}</strong></p></div>
            <div className="dugmeler">
              <button className="ana" onClick={() => setSecili(o)}>Satışa çıkar</button>
              <button disabled={mesgul} onClick={() => calistir(async () => { await gonder(`/oneriler/${o.oneriId}/reddet`); await v.yenile() })}>Kitabı saklayacağım</button>
            </div>
          </li>
        ))}
      </ul>
      {secili && <OneriOnayi o={secili} kapat={() => setSecili(null)} mesgul={mesgul} hata={hata} onayla={(b) => calistir(async () => { const { ilanId } = await gonder(`/oneriler/${secili.oneriId}/onayla`, b); git('/ilan/' + ilanId) })} />}
    </div>
  )
}

function OneriOnayi({ o, kapat, onayla, mesgul, hata }) {
  const [f, setF] = useState({ kitapDurumu: 'IYI', fiyat: o.onerilenFiyat, aciklama: '' })
  const oneri = useVeri(`/fiyat-onerisi?kitapId=${o.kitap.kitapId}&durum=${f.kitapDurumu}`)
  return (
    <Pencere baslik="Satışa çıkar" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); onayla({ ...f, fiyat: Number(f.fiyat) }) }}>
        <p>{o.kitap.ad}</p>
        <Alan ad="Kitabın durumu"><select value={f.kitapDurumu} onChange={(e) => setF({ ...f, kitapDurumu: e.target.value })}>{Object.entries(KITAP_DURUMU).map(([k, a]) => <option key={k} value={k}>{a}</option>)}</select></Alan>
        <Alan ad="Fiyat (TL)" ipucu={oneri.veri && `Bu durum için öneri ${tl(oneri.veri.fiyat)}`}><input type="number" required min="1" step="0.01" value={f.fiyat} onChange={(e) => setF({ ...f, fiyat: e.target.value })} /></Alan>
        <Alan ad="Açıklama (isteğe bağlı)"><textarea rows={3} maxLength={1000} value={f.aciklama} onChange={(e) => setF({ ...f, aciklama: e.target.value })} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>İlanı yayımla</button>
      </form>
    </Pencere>
  )
}

export function Hesap() {
  const { ben, setBen } = useOturum()
  const [acik, setAcik] = useState(false)
  const [parola, setParola] = useState('')
  const { mesgul, hata, calistir } = useIslem()
  return (
    <div className="dar">
      <h1>Hesap</h1>
      <dl className="ozellik"><div><dt>Ad soyad</dt><dd>{ben.adSoyad}</dd></div><div><dt>E-posta</dt><dd>{ben.eposta}</dd></div></dl>
      <p><Link to="/aydinlatma">Aydınlatma metni</Link></p>
      {ben.rol === 'OGRENCI' && <button className="tehlike" onClick={() => setAcik(true)}>Hesabımı sil</button>}
      {acik && (
        <Pencere baslik="Hesabımı sil" kapat={() => setAcik(false)}>
          <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await gonder('/hesap/sil', { parola }); setBen(null) }) }}>
            <p>Adın, e-postan, mesajların ve ders seçimlerin silinir; ilanların kaldırılır. Bu işlem geri alınamaz.</p>
            <Alan ad="Onaylamak için parolanı yaz"><input type="password" required autoComplete="current-password" value={parola} onChange={(e) => setParola(e.target.value)} /></Alan>
            <Hata>{hata}</Hata>
            <button className="tehlike" disabled={mesgul}>Hesabımı sil</button>
          </form>
        </Pencere>
      )}
    </div>
  )
}
