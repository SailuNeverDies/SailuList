const $ = selector => document.querySelector(selector)
const root = document.documentElement
const scene = $('.scene')
const motion = $('#motion')
const play = $('#play')
const heart = $('#heart')
const art = $('.art')
const triangle = play.innerHTML
const pauseIcon = motion.innerHTML
const reduced = window.matchMedia('(prefers-reduced-motion: reduce)')

const tracks = [
  {name:'Sunset Drive', artist:'Juniper Lane', image:'coast.svg', alt:'Sunset drive past palm trees on the coast', liked:true},
  {name:'Afterglow', artist:'Orchid Bay', image:'sunset.svg', alt:'Sunset over a mountain lake', liked:false},
  {name:'Blue Orbit', artist:'The Evergreens', image:'orbit.svg', alt:'Bright turquoise planet with golden rings', liked:false}
]
let track = 0
let seconds = 84
let timer
let flip

const bloom = Array.from({length:360}, (_,i) => {
  const a = i*Math.PI/180
  const r = 221+25*Math.cos(a*10)
  return (i?'L':'M')+(r*Math.cos(a)).toFixed(2)+' '+(r*Math.sin(a)).toFixed(2)
})
$('#bloom').setAttribute('d',bloom.join('')+'Z')
$('.wave').innerHTML = [28,53,85,44,70,100,49,72,34].map((h,i) =>
  '<i style="--height:'+h+'%;animation-delay:-'+i*.21+'s"></i>'
).join('')

function updateTime() {
  $('.time').textContent = Math.floor(seconds/60)+':'+String(seconds%60).padStart(2,'0')
}

function changeTrack(delta) {
  track = (track+delta+tracks.length)%tracks.length
  const selected = tracks[track]
  root.dataset.side = track
  document.querySelector('meta[name=theme-color]').content = getComputedStyle(root).getPropertyValue('--surface').trim()
  $('#song').textContent = selected.name
  $('#artist').textContent = selected.artist
  heart.setAttribute('aria-pressed',selected.liked)
  art.src = selected.image
  art.alt = selected.alt
  seconds = 0
  updateTime()
  flip?.cancel()
  if(!root.classList.contains('paused') && art.animate) {
    flip = art.animate([
      {transform:'perspective(600px) rotateY(-75deg) scale(.86)',opacity:.45},
      {transform:'perspective(600px) rotateY(0) scale(1)',opacity:1}
    ],{duration:520,easing:'cubic-bezier(.16,1.2,.35,1)'})
  }
}
$('#prev').onclick = () => changeTrack(-1)
$('#next').onclick = $('.record').onclick = () => changeTrack(1)
const sleeve = $('.sleeve')
let gesture
sleeve.onpointerdown = event => {
  if(!event.isPrimary || event.button!==0) return
  sleeve.setPointerCapture(event.pointerId)
  gesture = {id:event.pointerId,x:event.clientX,y:event.clientY}
}
sleeve.onpointercancel = () => { gesture = null }
sleeve.onpointerup = event => {
  if(gesture?.id!==event.pointerId) return
  const dx = event.clientX-gesture.x
  const dy = event.clientY-gesture.y
  gesture = null
  if(Math.abs(dx)>32 && Math.abs(dx)>Math.abs(dy)) changeTrack(dx<0?1:-1)
}
heart.onclick = () => {
  const selected = tracks[track]
  selected.liked = !selected.liked
  heart.setAttribute('aria-pressed',selected.liked)
}

function setPlaying(playing) {
  clearInterval(timer)
  if(playing) timer = setInterval(() => {
    if(++seconds>=228) changeTrack(1)
    updateTime()
  },1000)
  scene.classList.toggle('playing',playing)
  play.setAttribute('aria-pressed',playing)
  play.setAttribute('aria-label',playing?'Pause silent preview':'Start silent preview')
  play.innerHTML = playing ? pauseIcon : triangle
}
play.onclick = () => setPlaying(!scene.classList.contains('playing'))

function setMotion(enabled) {
  root.classList.toggle('paused',!enabled)
  root.classList.toggle('motion-enabled',enabled)
  if(!enabled) {
    flip?.cancel()
    setPlaying(false)
  }
  motion.innerHTML = enabled ? pauseIcon : triangle
  motion.title = enabled ? 'Pause animations' : 'Resume animations'
  motion.setAttribute('aria-label',motion.title)
}
setMotion(!reduced.matches)
motion.onclick = () => setMotion(root.classList.contains('paused'))
reduced.addEventListener?.('change', e => setMotion(!e.matches))

const cards = [...document.querySelectorAll('.card')]
const modal = $('dialog')
const descriptions = [
  'Follow the current line while music plays. Turn on translation to understand the words or romanization to read another writing system.',
  'Invite friends to a shared session. Listen Together keeps playback in sync while you listen from different places.',
  'Move playback from your phone to a compatible speaker or TV. Android supports Google Cast, F-Cast, Sonos and DLNA.'
]
let slide = 0
function show(i) {
  slide = i
  const card = cards[i]
  const demo = $('#demo')
  demo.className = card.classList[1]
  demo.replaceChildren(card.querySelector('.illustration').cloneNode(true))
  $('#title').textContent = card.querySelector('strong').textContent
  $('#info').textContent = descriptions[i]
  $('#step').textContent = (i+1)+' / 3'
  $('#advance').textContent = i===2?'Done':'Next feature →'
  if(!modal.open) modal.showModal()
}
cards.forEach((c,i) => c.onclick = () => show(i))
$('#advance').onclick = () => slide===2?modal.close():show(slide+1)
$('#close').onclick = () => modal.close()
modal.onclick = e => {
  const r = modal.getBoundingClientRect()
  if(e.target===modal && (e.clientX<r.left || e.clientX>r.right || e.clientY<r.top || e.clientY>r.bottom)) modal.close()
}
