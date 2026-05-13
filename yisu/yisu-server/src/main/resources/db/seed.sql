USE yisu_config;

-- 默认主题
INSERT INTO site_config (config_type, config_key, config_value) VALUES
('active_theme', 'current', 'default-dark'),
('css_var', '--primary', '#1D4ED8'),
('css_var', '--accent', '#0EA5E9'),
('css_var', '--text-primary', '#1E293B'),
('css_var', '--bg-dark', '#0F172A'),
('css_var', '--radius-sm', '6px'),
('css_var', '--shadow-md', '0 8px 32px rgba(29,78,216,.25)'),
('button_preset', 'primary', '{"backgroundColor":"linear-gradient(135deg, #1D4ED8, #3B82F6)","textColor":"#FFFFFF","borderColor":"transparent","borderRadius":"6px","paddingX":"22px","paddingY":"10px","fontSize":"0.92rem","fontWeight":"600","shadow":"0 8px 32px rgba(29,78,216,.25)","hoverBackgroundColor":"linear-gradient(135deg, #1E3A8A, #1D4ED8)","hoverTransform":"translateY(-2px)"}'),
('button_preset', 'outline', '{"backgroundColor":"transparent","textColor":"#1D4ED8","borderColor":"#1D4ED8","borderRadius":"6px","paddingX":"22px","paddingY":"10px","fontSize":"0.92rem","fontWeight":"600","shadow":"none","hoverBackgroundColor":"rgba(29,78,216,0.08)","hoverTransform":"none"}'),
('button_preset', 'ghost', '{"backgroundColor":"transparent","textColor":"#FFFFFF","borderColor":"rgba(255,255,255,0.3)","borderRadius":"6px","paddingX":"22px","paddingY":"10px","fontSize":"0.92rem","fontWeight":"600","shadow":"none","hoverBackgroundColor":"rgba(255,255,255,0.1)","hoverTransform":"none"}'),
('button_preset', 'white', '{"backgroundColor":"#FFFFFF","textColor":"#1D4ED8","borderColor":"transparent","borderRadius":"6px","paddingX":"22px","paddingY":"10px","fontSize":"0.92rem","fontWeight":"600","shadow":"0 4px 16px rgba(0,0,0,0.1)","hoverBackgroundColor":"#F1F5F9","hoverTransform":"translateY(-1px)"}'),
('button_preset', 'danger', '{"backgroundColor":"#DC2626","textColor":"#FFFFFF","borderColor":"transparent","borderRadius":"6px","paddingX":"22px","paddingY":"10px","fontSize":"0.92rem","fontWeight":"600","shadow":"0 4px 16px rgba(220,38,38,0.25)","hoverBackgroundColor":"#B91C1C","hoverTransform":"translateY(-1px)"}');
