import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { api, gonder, koy, sil, useIslem, useVeri } from '../api.js'
import { Alan, Bos, DURUM_ACIKLAMA, Etiket, Hata, ILAN_DURUMU, ilanFiyati, Kapak, KITAP_DURUMU, Pencere, tl, TUR, Yukleme } from '../ortak.jsx'

export function Ilanlarim() {
  const v = useVeri('/ilanlar/benim')
  const { mesgul, hata, calistir } = useIslem()
  const [onay, setOnay] = useState(null)
  const yap = (is) => calistir(async () => { await is(); setOnay(null); await v.yenile() })
  return (
    <>
      <div className="baslik-satiri"><h1>İlanlarım</h1><Link to="/ilan-ver" className="dugme ana">İlan ver</Link></div>
      {!onay && <Hata>{hata}</Hata>}
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos yol="/ilan-ver" dugme="İlan ver">Henüz ilanın yok. Kullanmadığın ders kitabını birkaç dakikada ilana çevirebilirsin.</Bos>}
      <ul className="ilanlar">
        {v.veri?.map((i) => (
          <li className="ilan" key={i.ilanId}>
            <Kapak ilan={i} />
            <div className="ilan-orta">
              <h3><Link to={'/ilan/' + i.ilanId}>{i.kitap.ad}</Link></h3>
              <p><Etiket durum={i.durum} ad={ILAN_DURUMU[i.durum]} /> <span className="soluk">{i.dersKodu}, {TUR[i.tur].toLocaleLowerCase('tr')}</span></p>
              <div className="dugmeler">
                {i.durum === 'TASLAK' && <button className="ana" disabled={mesgul} onClick={() => yap(() => gonder(`/ilanlar/${i.ilanId}/yayimla`))}>Yayımla</button>}
                {['TASLAK', 'YAYINDA'].includes(i.durum) && <Link className="dugme" to={'/ilan-duzenle/' + i.ilanId}>Düzenle</Link>}
                {i.durum === 'YAYINDA' && <button onClick={() => setOnay({ i, tur: 'satildi' })}>Satıldı</button>}
                {['TASLAK', 'YAYINDA'].includes(i.durum) && <button onClick={() => setOnay({ i, tur: 'kaldir' })}>{i.durum === 'TASLAK' ? 'Taslağı sil' : 'Kaldır'}</button>}
                {i.durum === 'REZERVE' && <Link className="dugme" to="/teslimler">Teslime git</Link>}
              </div>
            </div>
            <strong className="fiyat">{ilanFiyati(i)}</strong>
          </li>
        ))}
      </ul>
      {onay && (
        <Pencere baslik={onay.tur === 'satildi' ? 'Satıldı olarak kapat' : onay.i.durum === 'TASLAK' ? 'Taslağı sil' : 'İlanı kaldır'} kapat={() => setOnay(null)}>
          <p>{onay.i.durum === 'TASLAK' ? 'Taslak ve fotoğrafları silinir.' : `"${onay.i.kitap.ad}" ilanı yayından kalkar ve bekleyen teklifler reddedilir. Bu işlem geri alınamaz.`}</p>
          <Hata>{hata}</Hata>
          <div className="dugmeler">
            <button className="ana" disabled={mesgul} onClick={() => yap(() => (onay.tur === 'satildi' ? gonder(`/ilanlar/${onay.i.ilanId}/satildi`) : sil('/ilanlar/' + onay.i.ilanId)))}>{onay.tur === 'satildi' ? 'Kapat' : onay.i.durum === 'TASLAK' ? 'Sil' : 'Kaldır'}</button>
            <button onClick={() => setOnay(null)}>Vazgeç</button>
          </div>
        </Pencere>
      )}
    </>
  )
}

const BOS = { dersKodu: '', kitapId: '', tur: 'SATIS', kitapDurumu: '', fiyat: '', aciklama: '' }

export function IlanFormu() {
  const { id } = useParams()
  const git = useNavigate()
  const mevcut = useVeri(id ? '/ilanlar/' + id : null)
  const dersler = useVeri('/dersler')
  const [f, setF] = useState(BOS)
  const [oneri, setOneri] = useState(null)
  const [yeniKitap, setYeniKitap] = useState(false)
  const [dosyalar, setDosyalar] = useState([])
  const kayitId = useRef(id ?? null) // fotoğraf yüklemesi yarıda kalırsa ikinci ilan açılmasın
  const kitaplar = useVeri(f.dersKodu ? `/dersler/${f.dersKodu}/kitaplar` : null)
  const { mesgul, hata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.value, ...(ad === 'dersKodu' ? { kitapId: '' } : {}) })
  const yayinda = mevcut.veri?.ozet.durum === 'YAYINDA'
  const eskiFoto = mevcut.veri?.fotograflar ?? []

  useEffect(() => {
    if (!mevcut.veri) return
    const { ozet: o, aciklama } = mevcut.veri
    setF({ dersKodu: o.dersKodu, kitapId: String(o.kitap.kitapId), tur: o.tur, kitapDurumu: o.kitapDurumu ?? '', fiyat: o.tur === 'SATIS' ? o.fiyat ?? '' : '', aciklama: aciklama ?? '' })
  }, [mevcut.veri])

  useEffect(() => {
    setOneri(null)
    if (!f.kitapId || !f.kitapDurumu || f.tur !== 'SATIS') return
    let gecerli = true
    api(`/fiyat-onerisi?kitapId=${f.kitapId}&durum=${f.kitapDurumu}`).then((o) => gecerli && setOneri(o)).catch(() => {})
    return () => { gecerli = false }
  }, [f.kitapId, f.kitapDurumu, f.tur])

  const kaydet = (yayimla) => calistir(async () => {
    const govde = { kitapId: f.kitapId ? Number(f.kitapId) : null, dersKodu: f.dersKodu, tur: f.tur, kitapDurumu: f.kitapDurumu || null, fiyat: f.tur === 'SATIS' && f.fiyat !== '' ? Number(f.fiyat) : null, aciklama: f.aciklama }
    if (kayitId.current) await koy('/ilanlar/' + kayitId.current, govde)
    else kayitId.current = (await gonder('/ilanlar', govde)).ilanId
    for (const d of [...dosyalar]) {
      await api(`/ilanlar/${kayitId.current}/fotograflar`, { yontem: 'POST', dosya: d })
      setDosyalar((l) => l.filter((x) => x !== d))
    }
    if (yayimla) await gonder(`/ilanlar/${kayitId.current}/yayimla`)
    git('/ilanlarim')
  })

  if (id && !mevcut.veri) return <Yukleme {...mevcut} />
  return (
    <div className="dar">
      <h1>{id ? 'İlanı düzenle' : 'İlan ver'}</h1>
      <form onSubmit={(e) => { e.preventDefault(); kaydet(!yayinda) }}>
        <Alan ad="Ders"><select required disabled={yayinda} value={f.dersKodu} onChange={yaz('dersKodu')}><option value="">Kitabın kullanıldığı dersi seç</option>{dersler.veri?.map((d) => <option key={d.dersKodu} value={d.dersKodu}>{d.dersKodu} {d.ad}</option>)}</select></Alan>
        <Alan ad="Kitap"><select required disabled={!f.dersKodu || yayinda} value={f.kitapId} onChange={yaz('kitapId')}><option value="">{f.dersKodu ? 'Kitabı seç' : 'Önce dersi seç'}</option>{kitaplar.veri?.map(({ kitap }) => <option key={kitap.kitapId} value={kitap.kitapId}>{kitap.ad}, {kitap.yazar}</option>)}</select></Alan>
        {f.dersKodu && !yayinda && <button type="button" className="yalin" onClick={() => setYeniKitap(true)}>Kitap listede yok, ekle</button>}

        <fieldset disabled={yayinda}>
          <legend>Nasıl vereceksin?</legend>
          <div className="secenekler">{Object.entries(TUR).map(([k, a]) => <label key={k}><input type="radio" name="tur" value={k} checked={f.tur === k} onChange={yaz('tur')} /><span>{a}</span></label>)}</div>
        </fieldset>
        <fieldset>
          <legend>Kitabın durumu</legend>
          <div className="secenekler genis">{Object.entries(KITAP_DURUMU).map(([k, a]) => <label key={k}><input type="radio" name="durum" value={k} checked={f.kitapDurumu === k} onChange={yaz('kitapDurumu')} /><span>{a}<small>{DURUM_ACIKLAMA[k]}</small></span></label>)}</div>
        </fieldset>
        {f.tur === 'SATIS' && (
          <>
            <Alan ad="Fiyat (TL)"><input type="number" min="1" step="0.01" value={f.fiyat} onChange={yaz('fiyat')} /></Alan>
            {oneri && <div className="oneri"><p>Önerilen fiyat <strong>{tl(oneri.fiyat)}</strong></p><p>{oneri.gerekce}</p>{Number(f.fiyat) !== oneri.fiyat && <button type="button" onClick={() => setF({ ...f, fiyat: oneri.fiyat })}>Önerilen fiyatı kullan</button>}</div>}
          </>
        )}
        <Alan ad="Açıklama (isteğe bağlı)"><textarea rows={4} maxLength={1000} placeholder="Not, çizik ya da eksik sayfa varsa yaz" value={f.aciklama} onChange={yaz('aciklama')} /></Alan>

        <fieldset>
          <legend>Fotoğraflar</legend>
          <div className="foto-secim">
            {eskiFoto.map((x) => <figure key={x}><img src={'/api/fotograflar/' + x} alt="Eklenen fotoğraf" /><button type="button" onClick={() => calistir(async () => { await sil(`/ilanlar/${id}/fotograflar/${x}`); await mevcut.yenile() })}>Sil</button></figure>)}
            {dosyalar.map((d) => <SecilenFoto key={d.name + d.lastModified} dosya={d} sil={() => setDosyalar(dosyalar.filter((x) => x !== d))} />)}
          </div>
          {eskiFoto.length + dosyalar.length < 4 && (
            <Alan ad="Fotoğraf ekle" ipucu="En fazla 4 fotoğraf, her biri 5 MB'ı geçmeyen JPG ya da PNG.">
              <input type="file" accept="image/jpeg,image/png" multiple onChange={(e) => { setDosyalar([...dosyalar, ...e.target.files].slice(0, 4 - eskiFoto.length)); e.target.value = '' }} />
            </Alan>
          )}
        </fieldset>
        <Hata>{hata}</Hata>
        <div className="dugmeler">
          <button className="ana" disabled={mesgul}>{yayinda ? 'Değişiklikleri kaydet' : 'Yayımla'}</button>
          {!yayinda && <button type="button" disabled={mesgul} onClick={() => kaydet(false)}>Taslak olarak kaydet</button>}
        </div>
      </form>
      {yeniKitap && <KitapEkle dersKodu={f.dersKodu} kapat={() => setYeniKitap(false)} eklendi={async (k) => { await kitaplar.yenile(); setF((x) => ({ ...x, kitapId: String(k.kitapId) })); setYeniKitap(false) }} />}
    </div>
  )
}

function SecilenFoto({ dosya, sil }) {
  const [adres, setAdres] = useState(null)
  useEffect(() => {
    const a = URL.createObjectURL(dosya)
    setAdres(a)
    return () => URL.revokeObjectURL(a)
  }, [dosya])
  return <figure>{adres && <img src={adres} alt={dosya.name} />}<button type="button" onClick={sil}>Çıkar</button></figure>
}

/** Öğrenci ve yönetici aynı pencereyi kullanır; yönetici kaynak türünü de seçer. */
export function KitapEkle({ dersKodu, dersler, kapat, eklendi, yonetici }) {
  const [f, setF] = useState({ dersKodu: dersKodu ?? '', isbn: '', ad: '', yazar: '', baski: '', yeniFiyat: '', kaynakTuru: 'ZORUNLU' })
  const [bilgi, setBilgi] = useState(null)
  const { mesgul, hata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.value })
  const sorgula = () => calistir(async () => {
    const k = await api('/kitap-bilgi/' + encodeURIComponent(f.isbn.trim()))
    setBilgi({ KATALOG: 'Bu kitap katalogda var. Kaydedersen derse bağlanır.', KITAP_BILGI_SERVISI: 'Bilgiler bulundu, kontrol edip kaydet.', BULUNAMADI: 'Bu ISBN bulunamadı. Bilgileri elle yaz.', ULASILAMADI: 'Kitap bilgi servisine ulaşılamadı. Bilgileri elle yaz.' }[k.kaynak])
    setF((x) => ({ ...x, isbn: k.isbn, ad: k.ad || x.ad, yazar: k.yazar || x.yazar }))
  })
  return (
    <Pencere baslik="Kitap ekle" kapat={kapat}>
      <form onSubmit={(e) => {
        e.preventDefault()
        calistir(async () => eklendi(await gonder(yonetici ? '/yonetim/kitaplar' : '/kitaplar', { ...f, baski: f.baski ? Number(f.baski) : null, yeniFiyat: Number(f.yeniFiyat) })))
      }}>
        {dersler && <Alan ad="Ders"><select required value={f.dersKodu} onChange={yaz('dersKodu')}><option value="">Seç</option>{dersler.map((d) => <option key={d.dersKodu} value={d.dersKodu}>{d.dersKodu} {d.ad}</option>)}</select></Alan>}
        <Alan ad="ISBN" ipucu="Arka kapaktaki barkodun altında yazar."><input value={f.isbn} onChange={yaz('isbn')} inputMode="numeric" /></Alan>
        <button type="button" disabled={mesgul || !f.isbn.trim()} onClick={sorgula}>Bilgileri getir</button>
        {bilgi && <p className="bilgi" role="status">{bilgi}</p>}
        <Alan ad="Kitap adı"><input required maxLength={240} value={f.ad} onChange={yaz('ad')} /></Alan>
        <Alan ad="Yazar"><input required maxLength={240} value={f.yazar} onChange={yaz('yazar')} /></Alan>
        <div className="yan-yana">
          <Alan ad="Baskı"><input type="number" min="1" max="200" value={f.baski} onChange={yaz('baski')} /></Alan>
          <Alan ad="Yeni fiyatı (TL)"><input required type="number" min="1" step="0.01" value={f.yeniFiyat} onChange={yaz('yeniFiyat')} /></Alan>
        </div>
        {yonetici && <Alan ad="Kaynak türü"><select value={f.kaynakTuru} onChange={yaz('kaynakTuru')}><option value="ZORUNLU">Zorunlu</option><option value="YARDIMCI">Yardımcı</option></select></Alan>}
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Kitabı ekle</button>
      </form>
    </Pencere>
  )
}
