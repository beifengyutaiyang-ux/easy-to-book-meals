/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      // 苔庭 Quiet Garden Token：苔绿系（2.2 原型 --green #68785F / 左侧导航 --moss #718568）
      // 指示条、分类激活态、植物元素用 moss；深色文字/品牌用 moss-deep；侧栏底用 moss-pale。
      colors: {
        moss: {
          DEFAULT: '#718568',
          deep: '#53664B',
          pale: '#E8EDE4',
          soft: '#DCE4D4',
        },
      },
      // 标题用系统衬线（Georgia / Songti SC），不引入新字体资产
      fontFamily: {
        serif: ['Georgia', '"Songti SC"', '"SimSun"', 'serif'],
      },
    },
  },
  plugins: [
    require('daisyui'),
  ],
  // B1 共享设计 Token（唯一色值来源，Q2-A：全局 daisyUI 自定义主题）
  // 顾客端、商家后台、平台后台、登录页共用；AdminLayout/各页不再各自硬编码同一组色值。
  // 主按钮文字用深色 #252723（Q10-A：#B69A70 配白字对比度仅约 2.5:1）。
  daisyui: {
    themes: [
      {
        light: {
          "color-scheme": "light",
          "primary": "#B69A70",
          "primary-content": "#252723",
          "secondary": "#8A744E",
          "secondary-content": "#FCFBF8",
          "accent": "#B69A70",
          "accent-content": "#252723",
          "neutral": "#252723",
          "neutral-content": "#FCFBF8",
          "base-100": "#FCFBF8",
          "base-200": "#F6F4EF",
          "base-300": "#E7E2D8",
          "base-content": "#252723",
        },
      },
    ],
  },
}
