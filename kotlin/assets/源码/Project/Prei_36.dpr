program Prei_36;

uses
  Forms,
  Rei_36 in 'REI_36.PAS' {Rei40_36};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_36, Rei40_36);
  Application.Run;
end.
