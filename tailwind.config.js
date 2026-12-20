/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          900: '#0A192F',
          800: '#112240',
        },
        gold: {
          500: '#D4AF37',
          400: '#EAB308',
        },
      },
      fontFamily: {
        sans: ['Noto Sans Gujarati', 'Noto Sans Devanagari', 'Inter', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
