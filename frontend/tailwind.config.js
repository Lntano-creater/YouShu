/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          50: '#E8F0FE',
          100: '#C5DAFC',
          200: '#9EC1F9',
          300: '#77A8F6',
          400: '#5090F3',
          500: '#4A90D9',
          600: '#3A7BC8',
          700: '#2A66B7',
          800: '#1A51A6',
          900: '#0A3C95',
        },
        success: '#5CB85C',
        warning: '#F0AD4E',
        danger: '#D9534F',
      },
    },
  },
  plugins: [],
  // 避免与 Element Plus 样式冲突
  corePlugins: {
    preflight: false,
  },
}
