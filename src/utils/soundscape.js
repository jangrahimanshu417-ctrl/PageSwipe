// Web Audio API procedural ambient soundscapes (works 100% offline in Android WebView)
class AmbientEngine {
  constructor() {
    this.ctx = null;
    this.nodes = [];
    this.activeType = null;
  }

  stop() {
    this.nodes.forEach((n) => {
      try { n.stop && n.stop(); } catch (e) {}
      try { n.disconnect && n.disconnect(); } catch (e) {}
    });
    this.nodes = [];
    this.activeType = null;
  }

  start(type) {
    this.stop();
    if (!type || type === 'off') return;
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!this.ctx) this.ctx = new AudioCtx();
    if (this.ctx.state === 'suspended') this.ctx.resume();

    this.activeType = type;
    const bufferSize = this.ctx.sampleRate * 3;
    const buffer = this.ctx.createBuffer(1, bufferSize, this.ctx.sampleRate);
    const data = buffer.getChannelData(0);

    if (type === 'rain') {
      // Soft rain on window (filtered pink/brown noise)
      let b0 = 0, b1 = 0, b2 = 0;
      for (let i = 0; i < bufferSize; i++) {
        const white = Math.random() * 2 - 1;
        b0 = 0.997 * b0 + white * 0.029;
        b1 = 0.985 * b1 + white * 0.032;
        b2 = 0.950 * b2 + white * 0.048;
        data[i] = (b0 + b1 + b2 + white * 0.02) * 0.6;
      }
      const src = this.ctx.createBufferSource();
      src.buffer = buffer;
      src.loop = true;
      const filter = this.ctx.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.value = 1100;
      const gain = this.ctx.createGain();
      gain.gain.value = 0.22;
      src.connect(filter);
      filter.connect(gain);
      gain.connect(this.ctx.destination);
      src.start();
      this.nodes.push(src, filter, gain);
    } else if (type === 'fireplace') {
      // Deep hearth rumble + random ember crackles
      let lastOut = 0;
      for (let i = 0; i < bufferSize; i++) {
        const white = Math.random() * 2 - 1;
        lastOut = (lastOut + 0.02 * white) / 1.02;
        const pop = Math.random() > 0.9985 ? (Math.random() * 2 - 1) * 0.55 : 0;
        data[i] = lastOut * 2.2 + pop;
      }
      const src = this.ctx.createBufferSource();
      src.buffer = buffer;
      src.loop = true;
      const filter = this.ctx.createBiquadFilter();
      filter.type = 'bandpass';
      filter.frequency.value = 420;
      filter.Q.value = 0.7;
      const gain = this.ctx.createGain();
      gain.gain.value = 0.28;
      src.connect(filter);
      filter.connect(gain);
      gain.connect(this.ctx.destination);
      src.start();
      this.nodes.push(src, filter, gain);
    } else if (type === 'lofi') {
      // Warm vinyl crackle + Rhodes fifth chord hum
      for (let i = 0; i < bufferSize; i++) {
        const crackle = Math.random() > 0.997 ? (Math.random() * 2 - 1) * 0.25 : (Math.random() * 2 - 1) * 0.012;
        data[i] = crackle;
      }
      const src = this.ctx.createBufferSource();
      src.buffer = buffer;
      src.loop = true;

      const osc1 = this.ctx.createOscillator();
      const osc2 = this.ctx.createOscillator();
      osc1.type = 'sine';
      osc2.type = 'triangle';
      osc1.frequency.value = 174.61; // F3
      osc2.frequency.value = 261.63; // C4

      const gain = this.ctx.createGain();
      gain.gain.value = 0.045;
      const noiseGain = this.ctx.createGain();
      noiseGain.gain.value = 0.25;

      osc1.connect(gain);
      osc2.connect(gain);
      gain.connect(this.ctx.destination);
      src.connect(noiseGain);
      noiseGain.connect(this.ctx.destination);

      src.start();
      osc1.start();
      osc2.start();
      this.nodes.push(src, osc1, osc2, gain, noiseGain);
    }
  }
}

export const ambientEngine = new AmbientEngine();
