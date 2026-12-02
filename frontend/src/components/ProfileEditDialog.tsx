import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogTitle from '@mui/material/DialogTitle'
import TextField from '@mui/material/TextField'
import { useState, type SubmitEvent } from 'react'
import { removeIcon, updateProfile, uploadIcon, type Profile } from '../api/users'
import ImagePicker from './ImagePicker'
import UserAvatar from './UserAvatar'
import { useRestoreFocusOnClose } from './useRestoreFocusOnClose'

// サーバーと同じ数え方（Java の文字数＝JavaScript の length。絵文字などは、2 文字分に数える）
export const MAX_DISPLAY_NAME_LENGTH = 50
export const MAX_BIO_LENGTH = 160

interface Props {
  open: boolean
  profile: Profile
  onClose: () => void
  // 保存に成功したときに、サーバーが返した（直したあとの）プロフィールを渡す
  onSaved: (profile: Profile) => void
}

// 自分のプロフィールを直すダイアログ（UC-11）。直せるのは、表示名と自己紹介だけ（ユーザー名・メールは、変えられない）。
// 呼ぶ側は、開くたびに key を変えて、作り直す（前の入力が、残らないように）
export default function ProfileEditDialog({ open, profile, onClose, onSaved }: Props) {
  const [displayName, setDisplayName] = useState(profile.displayName)
  const [bio, setBio] = useState(profile.bio ?? '')
  // アイコン：新しく選んだ画像（まだ送っていない）と、「今のアイコンを外す」を選んだか
  const [iconFile, setIconFile] = useState<File | null>(null)
  const [removing, setRemoving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const restoreFocus = useRestoreFocusOnClose(open)

  const nameTooLong = displayName.length > MAX_DISPLAY_NAME_LENGTH
  const bioTooLong = bio.length > MAX_BIO_LENGTH
  // サーバーは、前後の空白を取ってから検査・保存する。ここも、同じ見方で「変わったか」を決める
  const textUnchanged = displayName.trim() === profile.displayName && bio.trim() === (profile.bio ?? '')
  const iconUnchanged = iconFile === null && !removing
  const canSubmit =
    displayName.trim().length > 0 && !nameTooLong && !bioTooLong && !(textUnchanged && iconUnchanged) && !submitting

  function handlePick(file: File | null) {
    setIconFile(file)
    // 新しい画像を選んだら、「外す」は取り消す（差し替えになる）
    if (file) setRemoving(false)
  }

  async function handleSubmit(e: SubmitEvent) {
    e.preventDefault()
    if (!canSubmit) return
    setSubmitting(true)
    setError(null)
    try {
      // 順番：アイコン → 文字。成功するたびに、画面へ最新のプロフィールを渡す
      // （文字だけ失敗しても、先に成功したアイコンは、画面に反映される）
      if (iconFile) {
        onSaved(await uploadIcon(profile.username, iconFile))
        setIconFile(null)
      } else if (removing) {
        onSaved(await removeIcon(profile.username))
        setRemoving(false)
      }
      if (!textUnchanged) {
        onSaved(await updateProfile(profile.username, { displayName, bio }))
      }
      onClose()
    } catch (err) {
      // 失敗したときは、閉じない。入力した内容も、残す
      setError(err instanceof Error ? err.message : 'エラーが起きました。もう一度、試してください')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Dialog
      open={open}
      onClose={submitting ? undefined : onClose}
      fullWidth
      maxWidth="sm"
      disableRestoreFocus={restoreFocus.disableRestoreFocus}
      slotProps={restoreFocus.slotProps}
    >
      <form onSubmit={handleSubmit} noValidate>
        <DialogTitle>プロフィールを編集</DialogTitle>
        <DialogContent>
          {error && (
            <Alert severity="error" sx={{ mb: 2 }}>
              {error}
            </Alert>
          )}
          <Box component="section" aria-label="アイコン画像" sx={{ mb: 1 }}>
            {/* 今のアイコン（あれば）。新しい画像を選ぶと、下のプレビューが見本になる */}
            {profile.iconUrl && !iconFile && (
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                {removing ? (
                  <UserAvatar displayName={profile.displayName} iconUrl={null} size={48} />
                ) : (
                  <UserAvatar displayName={profile.displayName} iconUrl={profile.iconUrl} size={48} />
                )}
                <Button color="inherit" onClick={() => setRemoving(!removing)} disabled={submitting}>
                  {removing ? '外すのをやめる' : '今のアイコンを外す'}
                </Button>
              </Box>
            )}
            <ImagePicker image={iconFile} onChange={handlePick} disabled={submitting} />
          </Box>
          <TextField
            label="表示名"
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            fullWidth
            autoFocus
            margin="dense"
            error={nameTooLong}
            helperText={`${displayName.length} / ${MAX_DISPLAY_NAME_LENGTH}${nameTooLong ? '（50 文字までです）' : ''}`}
          />
          <TextField
            label="自己紹介"
            value={bio}
            onChange={(e) => setBio(e.target.value)}
            multiline
            minRows={3}
            fullWidth
            margin="dense"
            error={bioTooLong}
            helperText={`${bio.length} / ${MAX_BIO_LENGTH}${bioTooLong ? '（160 文字までです）' : ''}`}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={onClose} disabled={submitting}>
            キャンセル
          </Button>
          <Button type="submit" variant="contained" disabled={!canSubmit}>
            保存
          </Button>
        </DialogActions>
      </form>
    </Dialog>
  )
}
