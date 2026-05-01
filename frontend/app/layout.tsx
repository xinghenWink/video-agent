import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'Video Agent - AI短剧生成平台',
  description: 'AI驱动的短剧自动生成平台',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="zh-CN">
      <body>{children}</body>
    </html>
  );
}
