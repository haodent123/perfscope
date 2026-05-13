export interface ButtonPreset {
  backgroundColor: string
  color: string
  borderColor?: string
  borderWidth?: string
  borderStyle?: string
  borderRadius?: string
  padding?: string
  fontSize?: string
  fontWeight?: string
  boxShadow?: string
  hoverBackgroundColor?: string
  hoverTransform?: string
  hoverColor?: string
  hoverBorderColor?: string
}

export interface ThemeConfig {
  preset: string
  cssVars: Record<string, string>
  buttons: Record<string, ButtonPreset>
}

export const defaultTheme: ThemeConfig = {
  preset: 'default-dark',
  cssVars: {
    '--primary': '#ff6b00',
    '--accent': '#ff9500',
    '--text-primary': '#ffffff',
    '--text-secondary': '#a0a0a0',
    '--bg-dark': '#0a0a0a',
    '--bg-card': '#1a1a1a',
    '--bg-hover': '#2a2a2a',
    '--border-color': '#333333',
    '--radius-sm': '4px',
    '--radius-md': '8px',
    '--shadow-md': '0 4px 12px rgba(0, 0, 0, 0.3)',
    '--shadow-lg': '0 8px 24px rgba(0, 0, 0, 0.4)',
    '--transition-fast': '0.15s ease',
    '--transition-normal': '0.3s ease',
  },
  buttons: {
    primary: {
      backgroundColor: '#ff6b00',
      color: '#ffffff',
      borderColor: '#ff6b00',
      borderWidth: '1px',
      borderStyle: 'solid',
      borderRadius: '8px',
      padding: '10px 24px',
      fontSize: '14px',
      fontWeight: '600',
      boxShadow: '0 4px 12px rgba(255, 107, 0, 0.3)',
      hoverBackgroundColor: '#ff8500',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#ffffff',
      hoverBorderColor: '#ff8500',
    },
    outline: {
      backgroundColor: 'transparent',
      color: '#ff6b00',
      borderColor: '#ff6b00',
      borderWidth: '1px',
      borderStyle: 'solid',
      borderRadius: '8px',
      padding: '10px 24px',
      fontSize: '14px',
      fontWeight: '600',
      boxShadow: 'none',
      hoverBackgroundColor: 'rgba(255, 107, 0, 0.1)',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#ff8500',
      hoverBorderColor: '#ff8500',
    },
    ghost: {
      backgroundColor: 'transparent',
      color: '#a0a0a0',
      borderColor: 'transparent',
      borderWidth: '1px',
      borderStyle: 'solid',
      borderRadius: '8px',
      padding: '10px 24px',
      fontSize: '14px',
      fontWeight: '500',
      boxShadow: 'none',
      hoverBackgroundColor: 'rgba(255, 255, 255, 0.05)',
      hoverTransform: 'none',
      hoverColor: '#ffffff',
      hoverBorderColor: 'transparent',
    },
    white: {
      backgroundColor: '#ffffff',
      color: '#0a0a0a',
      borderColor: '#ffffff',
      borderWidth: '1px',
      borderStyle: 'solid',
      borderRadius: '8px',
      padding: '10px 24px',
      fontSize: '14px',
      fontWeight: '600',
      boxShadow: '0 4px 12px rgba(255, 255, 255, 0.1)',
      hoverBackgroundColor: '#f0f0f0',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#0a0a0a',
      hoverBorderColor: '#f0f0f0',
    },
    danger: {
      backgroundColor: '#dc3545',
      color: '#ffffff',
      borderColor: '#dc3545',
      borderWidth: '1px',
      borderStyle: 'solid',
      borderRadius: '8px',
      padding: '10px 24px',
      fontSize: '14px',
      fontWeight: '600',
      boxShadow: '0 4px 12px rgba(220, 53, 69, 0.3)',
      hoverBackgroundColor: '#c82333',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#ffffff',
      hoverBorderColor: '#c82333',
    },
  },
}
