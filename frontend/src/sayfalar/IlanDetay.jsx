import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { gonder, useIslem, useVeri } from '../api.js'
import { Alan, Etiket, Hata, ILAN_DURUMU, ilanFiyati, Kapak, kalan, KITAP_DURUMU, Pencere, Puan, SEBEP, tarih, tl, TUR, useOturum, Yukleme } from '../ortak.jsx'

export function IlanDetay() {
  const { id } = useParams()
  const { ben } = useOturum()
  const git = useNavigate()
  const v = useVeri('/ilanlar/' + id)
  const [foto, setFoto] = useState(0)
  const [sikayet, setSikayet] = useState(false)
  const [sikayetEttim, setSikayetEttim] = useState(false)
  if (!v.veri) return <Yukleme {...v} />
  const d = v.veri
  const i = d.ozet
  const ogrenci = ben.rol === 'OGRENCI'
  return (
    <>
      <div className="detay">
        <div className="detay-foto">
          <Kapak buyuk ilan={i} fotograf={d.fotograflar[foto]} />
          {d.fotograflar.length > 1 && (
            <div className="kucukler">{d.fotograflar.map((f, n) => <button key={f} aria-label={`${n + 1}. fotoğraf`} aria-pressed={n === foto} onClick={() => setFoto(n)}><img src={'/api/fotograflar/' + f} alt="" /></button>)}</div>
          )}
        </div>
        <div>
          {i.durum !== 'YAYINDA' && <Etiket durum={i.durum} ad={ILAN_DURUMU[i.durum]} />}
          <h1>{i.kitap.ad}</h1>
          <p>{i.kitap.yazar}{i.kitap.baski ? `, ${i.kitap.baski}. baskı` : ''}</p>
          <p className="buyuk-fiyat">{ilanFiyati(i)}</p>
          <dl className="ozellik">
            <div><dt>Ders</dt><dd><Link to={ogrenci ? '/ara?q=' + i.dersKodu : '/'}>{i.dersKodu}</Link> {d.dersAdi}</dd></div>
            <div><dt>Durumu</dt><dd>{KITAP_DURUMU[i.kitapDurumu] ?? 'Seçilmedi'}</dd></div>
            <div><dt>Yenisi</dt><dd>{tl(i.kitap.yeniFiyat)}</dd></div>
            {i.tur === 'SATIS' && d.onerilenFiyat != null && <div><dt>Önerilen fiyat</dt><dd>{tl(d.onerilenFiyat)}</dd></div>}
            {i.kitap.isbn && <div><dt>ISBN</dt><dd>{i.kitap.isbn}</dd></div>}
            <div><dt>İlan tarihi</dt><dd>{tarih(i.olusturma)}</dd></div>
          </dl>
          {d.aciklama && <p className="aciklama">{d.aciklama}</p>}
          <section className="satici">
            <h2>{d.benim ? 'Bu senin ilanın' : i.satici.adSoyad}</h2>
            <p><Puan satici={i.satici} /></p>
            {d.yorumlar.filter((y) => y.yorum).slice(0, 3).map((y, n) => <blockquote key={n}>{y.yorum} <span className="soluk">{y.puan} / 5</span></blockquote>)}
          </section>
        </div>
        <aside className="teklif-kutu">
          {d.benim ? <Link className="dugme" to="/ilanlarim">İlanlarımı yönet</Link> : ogrenci && (
            <>
              <TeklifFormu key={i.ilanId} d={d} yenile={v.yenile} />
              <button onClick={() => git(`/mesajlar/${i.ilanId}/${i.satici.kullaniciId}`)}>Satıcıya mesaj yaz</button>
              {d.sikayetEttim || sikayetEttim ? <p className="soluk">Bu ilanı şikâyet ettin.</p> : <button className="yalin" onClick={() => setSikayet(true)}>İlanı şikâyet et</button>}
            </>
          )}
        </aside>
      </div>
      {sikayet && <SikayetPenceresi id={id} kapat={() => setSikayet(false)} bitti={() => { setSikayet(false); setSikayetEttim(true) }} />}
    </>
  )
}

function TeklifFormu({ d, yenile }) {
  const i = d.ozet
  const mevcut = d.acikTeklifim
  const [fiyat, setFiyat] = useState(mevcut?.fiyat ?? i.fiyat ?? '')
  const [not, setNot] = useState(mevcut?.not ?? '')
  const [takas, setTakas] = useState(mevcut?.takasIlaniId ?? '')
  const benim = useVeri(i.tur === 'TAKAS' ? '/ilanlar/benim' : null)
  const [gonderildi, setGonderildi] = useState(false)
  const { mesgul, hata, calistir } = useIslem()

  if (mevcut?.durum === 'KARSI_TEKLIF') return <p className="bilgi">Satıcı {tl(mevcut.karsiFiyat)} karşı teklif verdi. <Link to="/teklifler">Yanıtla</Link></p>
  if (mevcut?.durum === 'ASKIDA') return <p className="bilgi">Kitap başka bir alıcıya ayrıldı. Teklifin askıda, teslim iptal olursa yeniden sıraya girer.</p>
  if (i.durum !== 'YAYINDA') return <p className="bilgi">{i.durum === 'REZERVE' ? 'Bu kitap bir alıcıya ayrıldı.' : 'Bu ilan yayında değil.'}</p>
  const uygun = benim.veri?.filter((x) => x.durum === 'YAYINDA') ?? []
  if (i.tur === 'TAKAS' && benim.veri && uygun.length === 0) return <p className="bilgi">Takas önermek için yayında bir ilanın olmalı. <Link to="/ilan-ver">İlan ver</Link></p>

  const ad = mevcut ? 'Teklifi güncelle' : { SATIS: 'Teklif gönder', TAKAS: 'Takas öner', BAGIS: 'Kitabı iste' }[i.tur]
  return (
    <form onSubmit={async (e) => {
      e.preventDefault()
      if (await calistir(() => gonder('/teklifler', { ilanId: i.ilanId, fiyat: i.tur === 'SATIS' ? Number(fiyat) : null, not, takasIlaniId: takas ? Number(takas) : null }))) { setGonderildi(true); yenile() }
    }}>
      <h2>{{ SATIS: 'Teklif ver', TAKAS: 'Takas öner', BAGIS: 'Kitabı iste' }[i.tur]}</h2>
      {mevcut && <p className="bilgi" role="status">{gonderildi ? 'Teklifin gönderildi. ' : 'Bekleyen teklifin var. '}Satıcının yanıtı için {kalan(mevcut.sonGecerlilik)}.</p>}
      {i.tur === 'SATIS' && <Alan ad="Teklifin (TL)" ipucu={`İlan fiyatı ${tl(i.fiyat)}`}><input type="number" required min="1" max={i.fiyat} step="0.01" value={fiyat} onChange={(e) => setFiyat(e.target.value)} /></Alan>}
      {i.tur === 'TAKAS' && <Alan ad="Karşılığında vereceğin ilan"><select required value={takas} onChange={(e) => setTakas(e.target.value)}><option value="">Seç</option>{uygun.map((x) => <option key={x.ilanId} value={x.ilanId}>{x.kitap.ad} ({TUR[x.tur].toLocaleLowerCase('tr')})</option>)}</select></Alan>}
      <Alan ad="Not (isteğe bağlı)"><textarea rows={3} maxLength={500} value={not} onChange={(e) => setNot(e.target.value)} /></Alan>
      <Hata>{hata}</Hata>
      <button className="ana" disabled={mesgul}>{ad}</button>
    </form>
  )
}

function SikayetPenceresi({ id, kapat, bitti }) {
  const [sebep, setSebep] = useState('')
  const [aciklama, setAciklama] = useState('')
  const { mesgul, hata, calistir } = useIslem()
  return (
    <Pencere baslik="İlanı şikâyet et" kapat={kapat}>
      <form onSubmit={async (e) => { e.preventDefault(); if (await calistir(() => gonder(`/ilanlar/${id}/sikayet`, { sebep, aciklama }))) bitti() }}>
        <Alan ad="Sebep"><select required value={sebep} onChange={(e) => setSebep(e.target.value)}><option value="">Seç</option>{Object.entries(SEBEP).map(([k, a]) => <option key={k} value={k}>{a}</option>)}</select></Alan>
        <Alan ad="Açıklama (isteğe bağlı)" ipucu="Şikâyetini yalnızca yönetici görür."><textarea rows={4} maxLength={500} value={aciklama} onChange={(e) => setAciklama(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Şikâyet et</button>
      </form>
    </Pencere>
  )
}
