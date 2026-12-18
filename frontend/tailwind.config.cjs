module.exports = {
  content: ['../src/main/resources/static/*.{html,js}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50:'#eefcfc',100:'#d4f7f6',200:'#aeefee',300:'#76e2e0',400:'#35ccca',
          500:'#19b3b1',600:'#139091',700:'#147376',800:'#165b5e',900:'#174c4f'
        },
        amberwarm: {50:'#fffbeb',500:'#f59e0b',600:'#d97706'}
      },
      fontFamily: {sans: ['"Be Vietnam Pro"', 'Inter', '"Segoe UI"', 'sans-serif']}
    }
  }
};
