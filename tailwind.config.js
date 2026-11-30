/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        serif: ['"Playfair Display"', '"Merriweather"', 'Georgia', 'serif'],
        sans: ['"Inter"', 'system-ui', 'sans-serif'],
      },
      colors: {
        cloth: {
          burgundy: '#4A1D24',
          emerald: '#1B3B2B',
          navy: '#1A273B',
          ochre: '#8A5A2B',
          plum: '#341E38'
        },
        vellum: {
          50: '#FDFBF7',
          100: '#F7F2E7',
          200: '#EDE3D0',
          300: '#DFD0B4',
          800: '#3D3124',
          900: '#241C14'
        },
        brass: {
          300: '#E5C675',
          400: '#D4AF37',
          500: '#B59024',
          600: '#8C6D16'
        }
      }
    },
  },
  plugins: [],
}
