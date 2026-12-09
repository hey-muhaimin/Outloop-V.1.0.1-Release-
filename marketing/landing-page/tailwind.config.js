/** @type {import('tailwindcss').Config} */
module.exports = {
  darkMode: 'class',
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        obsidian: {
          DEFAULT: "#11100E",
          card: "#191714",
          elevated: "#221F1B",
          subtle: "#2A2622",
        },
        parchment: {
          DEFAULT: "#F3F1E9",
          card: "#FAF9F5",
          elevated: "#FFFFFF",
          subtle: "#ECE9DF",
        },
        sage: {
          DEFAULT: "#88C09E",
          dark: "#3A694F",
          light: "#E1F0E7",
        },
        amber: {
          DEFAULT: "#F5A623",
          dark: "#8F6018",
          light: "#FDF6EC",
        }
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', '-apple-system', 'BlinkMacSystemFont', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace'],
      },
    },
  },
  plugins: [],
}
