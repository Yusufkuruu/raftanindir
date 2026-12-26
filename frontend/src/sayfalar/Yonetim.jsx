import { useState } from 'react'
import { Link } from 'react-router'
import { api, gonder, koy, sil, useIslem, useVeri } from '../api.js'
import { Alan, Bos, Etiket, Hata, ILAN_DURUMU, Pencere, SEBEP, tarih, tl, useOturum, Yukleme, zaman } from '../ortak.jsx'
import { KitapEkle } from './Ilanlarim.jsx'

export function Katalog() {
  const dersler = useVeri('/yonetim/dersler')
  const kitaplar = useVeri('/yonetim/kitaplar')
  const [ara, setAra] = useState('')
  const [pencere, setPencere] = useState(null)
  const [csv, setCsv] = useState(null)
  const { mesgul, hata, calistir } = useIslem()
  const tazele = async () => { await Promise.all([dersler.yenile(), kitaplar.yenile()]); setPencere(null) }
  const s = ara.toLocaleLowerCase('tr')
  const liste = kitaplar.veri?.filter((k) => [k.kitap.ad, k.kitap.yazar, k.kitap.isbn, ...k.dersler.map((d) => d.dersKodu)].join(' ').toLocaleLowerCase('tr').includes(s))
  return (
    <>
      <div className="baslik-satiri"><h1>Katalog</h1><div className="dugmeler">
        <button className="ana" onClick={() => setPencere({ tur: 'kitap' })}>Kitap ekle</button>
        <button onClick={() => setPencere({ tur: 'ders', ders: null })}>Ders ekle</button>
        <label className="dugme">CSV yükle<input className="gizli" type="file" accept=".csv,text/csv" disabled={mesgul} onChange={(e) => { const d = e.target.files[0]; e.target.value = ''; if (d) calistir(async () => { setCsv(await api('/yonetim/katalog/csv', { yontem: 'POST', dosya: d })); await tazele() }) }} /></label>
      </div></div>
      <Hata>{hata}</Hata>
      {csv && <div className="bilgi" role="status"><p>{csv.eklenenDers} ders, {csv.eklenenKitap} kitap ve {csv.eklenenBag} ders bağı eklendi.</p>{csv.hatalar.length > 0 && <><p>{csv.hatalar.length} satır atlandı:</p><ul>{csv.hatalar.map((h) => <li key={h}>{h}</li>)}</ul></>}</div>}
      <details className="yardim"><summary>CSV biçimi</summary><p>Sütunları noktalı virgülle ayır, dosyayı UTF-8 kaydet:</p><code>dersKodu;dersAdi;bolum;isbn;kitapAdi;yazar;baski;yeniFiyat;kaynakTuru</code><p>Kaynak türü ZORUNLU ya da YARDIMCI olur. ISBN ve baskı boş kalabilir.</p></details>
      <h2>Kitaplar</h2>
      <Alan ad="Katalogda ara"><input type="search" value={ara} onChange={(e) => setAra(e.target.value)} placeholder="Kitap, yazar, ISBN ya da ders kodu" /></Alan>
      <Yukleme {...kitaplar} />
      <div className="tablo-kaydir"><table>
        <thead><tr><th>Kitap</th><th>Dersler</th><th className="sayi">Yeni fiyatı</th><th>Kütüphane</th><th><span className="gizli">İşlemler</span></th></tr></thead>
        <tbody>{liste?.map((k) => (
          <tr key={k.kitap.kitapId}>
            <td><strong>{k.kitap.ad}</strong><br /><span className="soluk">{k.kitap.yazar}{k.kitap.isbn && <><br />ISBN {k.kitap.isbn}</>}</span></td>
            <td>{k.dersler.map((d) => <div key={d.dersKodu}>{d.dersKodu} <span className="soluk">{d.kaynakTuru === 'ZORUNLU' ? 'zorunlu' : 'yardımcı'}</span></div>)}</td>
            <td className="sayi">{tl(k.kitap.yeniFiyat)}</td>
            <td>{k.kutuphane ? <>{k.kutuphane.kopyaSayisi} kopya<br /><span className="soluk">{k.kutuphane.yerNo}</span></> : <span className="soluk">Girilmedi</span>}</td>
            <td><div className="dugmeler dik"><button onClick={() => setPencere({ tur: 'duzelt', k })}>Düzelt</button><button onClick={() => setPencere({ tur: 'bag', k })}>Dersleri</button><button onClick={() => setPencere({ tur: 'kutuphane', k })}>Kütüphane</button></div></td>
          </tr>))}</tbody>
      </table></div>
      <h2>Dersler</h2>
      <div className="tablo-kaydir"><table>
        <thead><tr><th>Kod</th><th>Ders</th><th>Bölüm</th><th>Durum</th><th><span className="gizli">İşlemler</span></th></tr></thead>
        <tbody>{dersler.veri?.map((d) => <tr key={d.dersKodu}><td>{d.dersKodu}</td><td>{d.ad}</td><td>{d.bolum}</td><td>{d.aktif ? 'Açık' : 'Pasif'}</td><td><button onClick={() => setPencere({ tur: 'ders', ders: d })}>Düzelt</button></td></tr>)}</tbody>
      </table></div>
      {pencere?.tur === 'kitap' && <KitapEkle yonetici dersler={dersler.veri ?? []} kapat={() => setPencere(null)} eklendi={tazele} />}
      {pencere?.tur === 'ders' && <DersPenceresi ilk={pencere.ders} kapat={() => setPencere(null)} bitti={tazele} />}
      {pencere?.tur === 'duzelt' && <KitapDuzelt k={pencere.k.kitap} kapat={() => setPencere(null)} bitti={tazele} />}
      {pencere?.tur === 'kutuphane' && <Kutuphane k={pencere.k} kapat={() => setPencere(null)} bitti={tazele} />}
      {pencere?.tur === 'bag' && <Baglar k={kitaplar.veri.find((x) => x.kitap.kitapId === pencere.k.kitap.kitapId)} dersler={dersler.veri ?? []} kapat={() => setPencere(null)} yenile={kitaplar.yenile} />}
    </>
  )
}

function DersPenceresi({ ilk, kapat, bitti }) {
  const [f, setF] = useState(ilk ?? { dersKodu: '', ad: '', bolum: 'Bilgisayar Mühendisliği', aktif: true })
  const { mesgul, hata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.value })
  return (
    <Pencere baslik={ilk ? 'Dersi düzelt' : 'Ders ekle'} kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await gonder('/yonetim/dersler', f); await bitti() }) }}>
        <Alan ad="Ders kodu"><input required disabled={!!ilk} placeholder="BMT-315" value={f.dersKodu} onChange={yaz('dersKodu')} /></Alan>
        <Alan ad="Ders adı"><input required maxLength={160} value={f.ad} onChange={yaz('ad')} /></Alan>
        <Alan ad="Bölüm"><input required maxLength={120} value={f.bolum} onChange={yaz('bolum')} /></Alan>
        <label className="onay"><input type="checkbox" checked={f.aktif} onChange={(e) => setF({ ...f, aktif: e.target.checked })} /><span>Öğrenciler bu dersi seçebilsin</span></label>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Kaydet</button>
      </form>
    </Pencere>
  )
}

function KitapDuzelt({ k, kapat, bitti }) {
  const [f, setF] = useState({ ad: k.ad, yazar: k.yazar, isbn: k.isbn ?? '', baski: k.baski ?? '', yeniFiyat: k.yeniFiyat })
  const { mesgul, hata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.value })
  return (
    <Pencere baslik="Kitabı düzelt" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await koy('/yonetim/kitaplar/' + k.kitapId, { ...f, baski: f.baski ? Number(f.baski) : null, yeniFiyat: Number(f.yeniFiyat) }); await bitti() }) }}>
        <Alan ad="Kitap adı"><input required value={f.ad} onChange={yaz('ad')} /></Alan>
        <Alan ad="Yazar"><input required value={f.yazar} onChange={yaz('yazar')} /></Alan>
        <Alan ad="ISBN"><input value={f.isbn} onChange={yaz('isbn')} /></Alan>
        <div className="yan-yana"><Alan ad="Baskı"><input type="number" min="1" value={f.baski} onChange={yaz('baski')} /></Alan><Alan ad="Yeni fiyatı (TL)"><input required type="number" min="1" step="0.01" value={f.yeniFiyat} onChange={yaz('yeniFiyat')} /></Alan></div>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Kaydet</button>
      </form>
    </Pencere>
  )
}

function Kutuphane({ k, kapat, bitti }) {
  const [f, setF] = useState({ kopyaSayisi: k.kutuphane?.kopyaSayisi ?? 0, yerNo: k.kutuphane?.yerNo ?? '' })
  const { mesgul, hata, calistir } = useIslem()
  return (
    <Pencere baslik="Kütüphane kopyası" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await koy(`/yonetim/kitaplar/${k.kitap.kitapId}/kutuphane`, { ...f, kopyaSayisi: Number(f.kopyaSayisi) }); await bitti() }) }}>
        <p>{k.kitap.ad}</p>
        <Alan ad="Kopya sayısı"><input required type="number" min="0" value={f.kopyaSayisi} onChange={(e) => setF({ ...f, kopyaSayisi: e.target.value })} /></Alan>
        <Alan ad="Yer numarası"><input maxLength={60} value={f.yerNo} onChange={(e) => setF({ ...f, yerNo: e.target.value })} /></Alan>
        {k.kutuphane && <p className="soluk">Son güncelleme {tarih(k.kutuphane.guncellenme)}</p>}
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Kaydet</button>
      </form>
    </Pencere>
  )
}

function Baglar({ k, dersler, kapat, yenile }) {
  const [f, setF] = useState({ dersKodu: '', kaynakTuru: 'ZORUNLU' })
  const { mesgul, hata, calistir } = useIslem()
  return (
    <Pencere baslik="Kitabın dersleri" kapat={kapat}>
      <p>{k.kitap.ad}</p>
      <ul className="satirlar">{k.dersler.map((d) => <li key={d.dersKodu}><span>{d.dersKodu} <span className="soluk">{d.kaynakTuru === 'ZORUNLU' ? 'zorunlu' : 'yardımcı'}</span></span><button disabled={mesgul} onClick={() => calistir(async () => { await sil(`/yonetim/ders-kitap/${d.dersKodu}/${k.kitap.kitapId}`); await yenile() })}>Ayır</button></li>)}</ul>
      <form onSubmit={(e) => { e.preventDefault(); calistir(async () => { await gonder('/yonetim/ders-kitap', { ...f, kitapId: k.kitap.kitapId }); await yenile() }) }}>
        <div className="yan-yana">
          <Alan ad="Ders"><select required value={f.dersKodu} onChange={(e) => setF({ ...f, dersKodu: e.target.value })}><option value="">Seç</option>{dersler.map((d) => <option key={d.dersKodu} value={d.dersKodu}>{d.dersKodu} {d.ad}</option>)}</select></Alan>
          <Alan ad="Kaynak türü"><select value={f.kaynakTuru} onChange={(e) => setF({ ...f, kaynakTuru: e.target.value })}><option value="ZORUNLU">Zorunlu</option><option value="YARDIMCI">Yardımcı</option></select></Alan>
        </div>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Derse bağla</button>
      </form>
    </Pencere>
  )
}

export function Sikayetler() {
  const v = useVeri('/yonetim/sikayetler')
  const [secili, setSecili] = useState(null)
  const [hepsi, setHepsi] = useState(false)
  const ad = { ACIK: 'Karar bekliyor', KABUL: 'İlan kaldırıldı', REDDEDILDI: 'Reddedildi' }
  const liste = v.veri?.filter((s) => hepsi || s.durum === 'ACIK')
  return (
    <>
      <div className="baslik-satiri"><h1>Şikâyetler</h1><label className="onay"><input type="checkbox" checked={hepsi} onChange={(e) => setHepsi(e.target.checked)} /><span>Kapananları da göster</span></label></div>
      <p>Üç farklı kullanıcının açık şikâyeti olan ilan kendiliğinden incelemeye alınır ve aramadan çıkar.</p>
      <Yukleme {...v} />
      {liste?.length === 0 && <Bos>Karar bekleyen şikâyet yok.</Bos>}
      <ul className="satirlar">
        {liste?.map((s) => (
          <li key={s.sikayetId}>
            <div>
              <h3>{SEBEP[s.sebep]}: <Link to={'/ilan/' + s.ilanId}>{s.kitapAd}</Link></h3>
              <p>Satıcı {s.satici}, şikâyet eden {s.sikayetEden}</p>
              {s.aciklama && <blockquote>{s.aciklama}</blockquote>}
              {s.karar && <p>Gerekçe: {s.karar}</p>}
              <p><Etiket durum={s.durum} ad={ad[s.durum]} /> <span className="soluk">{zaman(s.olusturma)}, ilan {ILAN_DURUMU[s.ilanDurumu].toLocaleLowerCase('tr')}</span></p>
            </div>
            {s.durum === 'ACIK' && <button className="ana" onClick={() => setSecili(s)}>Karar ver</button>}
          </li>
        ))}
      </ul>
      {secili && <Karar s={secili} kapat={() => setSecili(null)} bitti={async () => { await v.yenile(); setSecili(null) }} />}
    </>
  )
}

function Karar({ s, kapat, bitti }) {
  const [karar, setKarar] = useState('')
  const { mesgul, hata, calistir } = useIslem()
  const ver = (kaldir) => calistir(async () => { await gonder(`/yonetim/sikayetler/${s.sikayetId}/karar`, { kaldir, karar }); await bitti() })
  return (
    <Pencere baslik="Karar ver" kapat={kapat}>
      <form onSubmit={(e) => { e.preventDefault(); ver(e.nativeEvent.submitter?.value === 'kaldir') }}>
        <p>{s.kitapAd}, {SEBEP[s.sebep].toLocaleLowerCase('tr')}</p>
        <Alan ad="Gerekçe" ipucu="İlan kaldırılırsa satıcı bu gerekçeyi görür."><textarea required rows={3} maxLength={500} value={karar} onChange={(e) => setKarar(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <div className="dugmeler"><button className="tehlike" value="kaldir" disabled={mesgul}>İlanı kaldır</button><button value="ret" disabled={mesgul}>Şikâyeti reddet</button></div>
      </form>
    </Pencere>
  )
}

export function DonemBitir() {
  const v = useVeri('/yonetim/donem')
  const { yenile } = useOturum()
  const [f, setF] = useState({ yeniAd: '', baslangic: '', bitis: '' })
  const [onay, setOnay] = useState(false)
  const [sonuc, setSonuc] = useState(null)
  const { mesgul, hata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.value })
  if (!v.veri) return <Yukleme {...v} />
  const d = v.veri
  return (
    <div className="dar">
      <h1>Dönem</h1>
      {sonuc && (
        <section className="bilgi" role="status">
          <h2>{sonuc.bitenDonem} bitti, {sonuc.yeniDonem} açıldı</h2>
          <p>{sonuc.ogrenciSayisi} öğrencinin dersleri tamamlandı, {sonuc.oneriSayisi} satış önerisi üretildi, {sonuc.kapananTalep} talep kapandı.</p>
          <p>{sonuc.gonderilenEposta} e-posta gönderildi{sonuc.basarisizEposta > 0 ? `, ${sonuc.basarisizEposta} e-posta gönderilemedi ve yeniden denenecek` : ''}.</p>
        </section>
      )}
      <p>Açık dönem <strong>{d.donem.ad}</strong>, {tarih(d.donem.baslangic)} ile {tarih(d.donem.bitis)} arası.</p>
      <h2>Dönemi bitirince</h2>
      <ol>
        <li>{d.ogrenciSayisi} öğrencinin dersleri tamamlandı olarak işaretlenir.</li>
        <li>Zorunlu kitaplar için {d.oneriSayisi} satış önerisi hazırlanır.</li>
        <li>{d.acikTalepSayisi} açık talep kapanır.</li>
        <li>Yeni dönem açılır ve önerisi olan öğrencilere e-posta gider.</li>
      </ol>
      <form onSubmit={(e) => { e.preventDefault(); setOnay(true) }}>
        <Alan ad="Yeni dönemin adı"><input required maxLength={60} placeholder="2026-2027 Bahar" value={f.yeniAd} onChange={yaz('yeniAd')} /></Alan>
        <div className="yan-yana"><Alan ad="Başlangıç"><input required type="date" value={f.baslangic} onChange={yaz('baslangic')} /></Alan><Alan ad="Bitiş"><input required type="date" min={f.baslangic} value={f.bitis} onChange={yaz('bitis')} /></Alan></div>
        <button className="ana">Dönemi bitir</button>
      </form>
      {onay && (
        <Pencere baslik="Dönemi bitir" kapat={() => setOnay(false)}>
          <p>{d.donem.ad} kapanacak, {f.yeniAd} açılacak. {d.ogrenciSayisi} öğrenci ve {d.oneriSayisi} öneri etkilenir. Bu işlem geri alınamaz.</p>
          <Hata>{hata}</Hata>
          <div className="dugmeler">
            <button className="ana" disabled={mesgul} onClick={() => calistir(async () => { setSonuc(await gonder('/yonetim/donem/bitir', { donemId: d.donem.donemId, ...f })); setOnay(false); setF({ yeniAd: '', baslangic: '', bitis: '' }); yenile(); await v.yenile() })}>Dönemi bitir</button>
            <button onClick={() => setOnay(false)}>Vazgeç</button>
          </div>
        </Pencere>
      )}
    </div>
  )
}

export function Raporlar() {
  const v = useVeri('/yonetim/raporlar')
  if (!v.veri) return <Yukleme {...v} />
  const { ozet, enCokTalep, dersler, oneriler } = v.veri
  const ust = Math.max(1, ...enCokTalep.map((t) => t.talep))
  return (
    <>
      <div className="baslik-satiri"><h1>Raporlar</h1><a className="dugme" href="/api/yonetim/raporlar/dersler.csv">Ders raporunu indir (CSV)</a></div>
      <dl className="ozet-satiri">
        {[['Öğrenci', ozet.ogrenci], ['Yayında ilan', ozet.yayindaIlan], ['Tamamlanan teslim', ozet.tamamlananTeslim], ['Açık talep', ozet.acikTalep], ['Açık şikâyet', ozet.acikSikayet], ['Gönderilemeyen e-posta', ozet.basarisizEposta]].map(([a, s]) => <div key={a}><dt>{a}</dt><dd>{s}</dd></div>)}
      </dl>
      <p>Satış ve bağışlarda öğrenciler, kitapların yeni fiyatına göre toplam <strong>{tl(ozet.ogrenciTasarrufu)}</strong> tasarruf etti.</p>
      <h2>En çok talep edilen kitaplar</h2>
      {enCokTalep.length === 0 ? <p className="soluk">Henüz talep yok.</p> : (
        <div className="tablo-kaydir"><table>
          <thead><tr><th>Kitap</th><th>Dersler</th><th>Talep</th><th className="sayi">Yayında ilan</th></tr></thead>
          <tbody>{enCokTalep.map((t) => <tr key={t.kitap}><td>{t.kitap}</td><td>{t.dersler}</td><td><span className="cubuk" style={{ width: (t.talep / ust) * 120 }} aria-hidden="true" /> {t.talep}</td><td className="sayi">{t.yayindaIlan}</td></tr>)}</tbody>
        </table></div>
      )}
      <h2>Derslere göre</h2>
      {dersler.length === 0 ? <p className="soluk">Henüz ilan yok.</p> : (
        <div className="tablo-kaydir"><table>
          <thead><tr><th>Ders</th><th className="sayi">İlan</th><th className="sayi">Teslim</th><th className="sayi">Ortalama satış</th></tr></thead>
          <tbody>{dersler.map((d) => <tr key={d.dersKodu}><td>{d.dersKodu} {d.ad}</td><td className="sayi">{d.ilan}</td><td className="sayi">{d.teslim}</td><td className="sayi">{d.ortalamaFiyat == null ? 'Satış yok' : tl(d.ortalamaFiyat)}</td></tr>)}</tbody>
        </table></div>
      )}
      <h2>Satış önerileri</h2>
      {oneriler.length === 0 ? <p className="soluk">Öneriler ilk dönem bitirilince burada görünür.</p> : (
        <div className="tablo-kaydir"><table>
          <thead><tr><th>Dönem</th><th className="sayi">Öneri</th><th className="sayi">İlana dönüşen</th><th className="sayi">Reddedilen</th></tr></thead>
          <tbody>{oneriler.map((o) => <tr key={o.donem}><td>{o.donem}</td><td className="sayi">{o.oneri}</td><td className="sayi">{o.onaylanan}</td><td className="sayi">{o.reddedilen}</td></tr>)}</tbody>
        </table></div>
      )}
    </>
  )
}

const ISLEM = {
  KITAP_EKLENDI: 'Kitap eklendi', KITAP_DUZELTILDI: 'Kitap düzeltildi', DERS_KAYDEDILDI: 'Ders kaydedildi', DERS_KITAP_BAGLANDI: 'Kitap derse bağlandı',
  DERS_KITAP_AYRILDI: 'Kitap dersten ayrıldı', CSV_YUKLENDI: 'CSV yüklendi', KUTUPHANE_GUNCELLENDI: 'Kütüphane bilgisi güncellendi', ILAN_KALDIRILDI: 'İlan kaldırıldı',
  SIKAYET_REDDEDILDI: 'Şikâyet reddedildi', DONEM_BITIRILDI: 'Dönem bitirildi', HESAP_SILINDI: 'Hesap silindi',
}

export function Denetim() {
  const v = useVeri('/yonetim/denetim')
  return (
    <>
      <h1>Denetim kaydı</h1>
      <Yukleme {...v} />
      {v.veri?.length === 0 && <Bos>Henüz kayıt yok.</Bos>}
      {v.veri?.length > 0 && (
        <div className="tablo-kaydir"><table>
          <thead><tr><th>Zaman</th><th>Kişi</th><th>İşlem</th><th>Ayrıntı</th></tr></thead>
          <tbody>{v.veri.map((k, n) => <tr key={n}><td>{zaman(k.zaman)}</td><td>{k.kullanici}</td><td>{ISLEM[k.islem] ?? k.islem}</td><td>{k.hedef}</td></tr>)}</tbody>
        </table></div>
      )}
    </>
  )
}
