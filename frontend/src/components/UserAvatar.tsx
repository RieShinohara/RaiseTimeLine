import Avatar from '@mui/material/Avatar'

interface Props {
  displayName: string
  // アイコン画像の URL。未設定は null
  iconUrl: string | null
  size?: number
}

// ユーザーのアイコン。画像があれば画像、なければ（読み込めないときも）表示名の頭文字の丸。
// 名前は、隣の表示名で読まれるので、読み上げからは外す（aria-hidden）
export default function UserAvatar({ displayName, iconUrl, size }: Props) {
  return (
    <Avatar
      aria-hidden
      src={iconUrl ?? undefined}
      slotProps={{ img: { alt: '' } }}
      sx={size ? { width: size, height: size, fontSize: size / 2.3 } : undefined}
    >
      {Array.from(displayName)[0] ?? '?'}
    </Avatar>
  )
}
