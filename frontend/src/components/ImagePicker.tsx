import ImageOutlinedIcon from '@mui/icons-material/ImageOutlined'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import { useEffect, useRef, useState, type ChangeEvent } from 'react'

// サーバーと同じ条件（IMG-3。docs/features/03-image.md）。ここは、早く知らせるための確認で、
// 本当の確認（中身まで見る）は、サーバーが行う
const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024

function problemOf(file: File): string | null {
  if (!ACCEPTED_TYPES.includes(file.type)) return '画像は JPEG・PNG・GIF・WebP にしてください'
  if (file.size === 0) return '画像のファイルが空です'
  if (file.size > MAX_IMAGE_BYTES) return '画像は 5MB までです'
  return null
}

// 選んだ画像の見本。ブラウザの中だけで使う仮の URL を作り、使い終わったら捨てる（まだ送っていない）
function Preview({ file }: { file: File }) {
  const ref = useRef<HTMLImageElement>(null)
  useEffect(() => {
    const url = URL.createObjectURL(file)
    if (ref.current) ref.current.src = url
    return () => URL.revokeObjectURL(url)
  }, [file])
  return (
    <Box
      component="img"
      ref={ref}
      alt="選んだ画像のプレビュー"
      sx={{ display: 'block', maxWidth: '100%', maxHeight: 200, borderRadius: '8px', mt: 1 }}
    />
  )
}

interface Props {
  image: File | null
  onChange: (image: File | null) => void
  disabled?: boolean
}

// 「画像を選ぶ」・プレビュー・「画像を外す」（1 投稿に 1 枚）
export default function ImagePicker({ image, onChange, disabled = false }: Props) {
  const inputRef = useRef<HTMLInputElement>(null)
  const [error, setError] = useState<string | null>(null)

  function handleChange(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    // 同じファイルを選び直しても、反応するように、毎回空にする
    e.target.value = ''
    if (!file) return
    const problem = problemOf(file)
    setError(problem)
    // 条件に合わないときは、画像なしにする（前に選んだ画像が、知らないうちに送られないように）
    onChange(problem ? null : file)
  }

  return (
    <Box sx={{ mt: 1 }}>
      <input
        ref={inputRef}
        type="file"
        accept={ACCEPTED_TYPES.join(',')}
        aria-label="画像ファイル"
        onChange={handleChange}
        hidden
      />
      <Button startIcon={<ImageOutlinedIcon />} onClick={() => inputRef.current?.click()} disabled={disabled}>
        {image ? '画像を選び直す' : '画像を選ぶ'}
      </Button>
      {image && (
        <Button color="inherit" onClick={() => onChange(null)} disabled={disabled}>
          画像を外す
        </Button>
      )}
      {error && (
        <Alert severity="error" sx={{ mt: 1 }}>
          {error}
        </Alert>
      )}
      {image && <Preview file={image} />}
    </Box>
  )
}
